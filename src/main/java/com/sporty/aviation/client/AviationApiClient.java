package com.sporty.aviation.client;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.sporty.aviation.client.support.CoordinateParser;
import com.sporty.aviation.domain.exception.UpstreamServiceException;
import com.sporty.aviation.domain.model.Airport;
import com.sporty.aviation.domain.port.AirportDataProvider;
import com.sporty.aviation.observability.CloudWatchMetricsPublisher;
import com.sporty.aviation.dto.provider.AviationApiAirportDto;

import org.apache.commons.lang3.StringUtils;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Adapter that talks to AviationAPI via {@link RestClient}.
 *
 * Resilience4j decorators are composed manually so we can keep control over the
 * execution model (timeout + retry + circuit breaker) and hook into metrics /
 * CloudWatch-style events from a single place.
 */
@Component
public class AviationApiClient implements AirportDataProvider {

	private static final Logger log = LoggerFactory.getLogger(AviationApiClient.class);
	private static final String PROVIDER = "AviationAPI";

	private static final ParameterizedTypeReference<Map<String, List<AviationApiAirportDto>>> RESPONSE_TYPE =
		new ParameterizedTypeReference<>() {
		};

	private final RestClient restClient;
	private final CircuitBreaker circuitBreaker;
	private final Retry retry;
	private final TimeLimiter timeLimiter;
	private final ExecutorService executorService;
	private final CloudWatchMetricsPublisher metricsPublisher;
	private final MeterRegistry meterRegistry;

	public AviationApiClient(
		RestClient aviationApiRestClient,
		CircuitBreaker aviationCircuitBreaker,
		Retry aviationRetry,
		TimeLimiter aviationTimeLimiter,
		ExecutorService aviationApiExecutorService,
		CloudWatchMetricsPublisher cloudWatchMetricsPublisher,
		MeterRegistry meterRegistry
	) {
		this.restClient = aviationApiRestClient;
		this.circuitBreaker = aviationCircuitBreaker;
		this.retry = aviationRetry;
		this.timeLimiter = aviationTimeLimiter;
		this.executorService = aviationApiExecutorService;
		this.metricsPublisher = cloudWatchMetricsPublisher;
		this.meterRegistry = meterRegistry;
	}

	/**
	 * Looks up an airport by ICAO code via the configured Aviation API endpoint.
	 *
	 * @param icaoCode ICAO identifier to query
	 * @return airport domain model if found, otherwise empty
	 * @throws UpstreamServiceException when the upstream is unavailable or a resilience policy rejects the call
	 */
	@Override
	public Optional<Airport> findByIcao(String icaoCode) {
		Supplier<Optional<Airport>> baseSupplier = () -> doFetch(icaoCode);
		Supplier<Optional<Airport>> circuitBreakerSupplier = CircuitBreaker.decorateSupplier(circuitBreaker, baseSupplier);
		Supplier<Optional<Airport>> retryingSupplier = Retry.decorateSupplier(retry, circuitBreakerSupplier);

		try {
			return timeLimiter.executeFutureSupplier(() ->
				CompletableFuture.supplyAsync(retryingSupplier::get, executorService)
			);
		}
		catch (Exception ex) {
			Throwable rootCause = unwrap(ex);

			if (rootCause instanceof io.github.resilience4j.circuitbreaker.CallNotPermittedException) {
				log.warn("Circuit breaker open when calling {} for ICAO {}", PROVIDER, icaoCode);
				metricsPublisher.publishCounter("AviationApiCircuitBreakerOpen", 1, Map.of("icao", icaoCode));
				throw new UpstreamServiceException(PROVIDER, "Upstream circuit breaker open", rootCause);
			}

			if (rootCause instanceof TimeoutException) {
				log.warn("Aviation API timed out for ICAO {}", icaoCode);
				metricsPublisher.publishCounter("AviationApiTimeout", 1, Map.of("icao", icaoCode));
				meterRegistry.counter("airport.lookup.timeout", "provider", PROVIDER).increment();
				throw new UpstreamServiceException(PROVIDER, "Upstream call timed out", rootCause);
			}

			if (rootCause instanceof UpstreamServiceException upstream) {
				throw upstream;
			}

			throw new UpstreamServiceException(PROVIDER, "Unexpected failure invoking Aviation API", rootCause);
		}
	}

	private Optional<Airport> doFetch(String icaoCode) {
		try {
			Map<String, List<AviationApiAirportDto>> response = restClient.get()
				.uri(uriBuilder -> uriBuilder.path("/airports").queryParam("apt", icaoCode).build())
				.retrieve()
				.body(RESPONSE_TYPE);

			List<AviationApiAirportDto> airports = response.getOrDefault(icaoCode, List.of());

			Optional<Airport> result = airports.stream()
				.findFirst()
				.map(dto -> toDomain(dto, icaoCode));

			if (result.isPresent()) {
				metricsPublisher.publishCounter("AviationApiLookupSuccess", 1, Map.of("icao", icaoCode));
				meterRegistry.counter("airport.lookup.success", "provider", PROVIDER).increment();
			}
			else {
				metricsPublisher.publishCounter("AviationApiLookupNotFound", 1, Map.of("icao", icaoCode));
				meterRegistry.counter("airport.lookup.notfound", "provider", PROVIDER, "status", "200")
					.increment();
			}
			return result;
		}
		catch (RestClientResponseException ex) {
			HttpStatusCode statusCode = ex.getStatusCode();
			int statusValue = statusCode.value();
			if (statusValue == 404 || statusValue == 400) {
				log.debug("Aviation API returned {} for ICAO {}: {}", statusValue, icaoCode, ex.getResponseBodyAsString());
				meterRegistry.counter("airport.lookup.notfound", "provider", PROVIDER, "status", String.valueOf(statusValue))
					.increment();
				return Optional.empty();
			}
			if (statusValue == 429) {
				log.warn("Aviation API rate limited request for ICAO {}", icaoCode);
				metricsPublisher.publishCounter("AviationApiRateLimited", 1, Map.of("icao", icaoCode));
				throw new UpstreamServiceException(PROVIDER, "Upstream rate limit encountered", ex);
			}
			log.warn("Aviation API returned {} for ICAO {}", statusValue, icaoCode, ex);
			metricsPublisher.publishCounter("AviationApiLookupFailure", 1, Map.of(
				"icao", icaoCode,
				"status", String.valueOf(statusValue)
			));
			throw new UpstreamServiceException(PROVIDER, "Upstream error %s".formatted(statusValue), ex);
		}
		catch (RestClientException ex) {
			log.warn("Aviation API call failed for ICAO {}", icaoCode, ex);
			metricsPublisher.publishCounter("AviationApiLookupFailure", 1, Map.of("icao", icaoCode));
			throw new UpstreamServiceException(PROVIDER, "Upstream call failed", ex);
		}
	}

	private Airport toDomain(AviationApiAirportDto dto, String expectedIcao) {
		// Provider returns coordinates in degrees/minutes/seconds, we normalise to decimal degrees to keep the domain model simple.
		double latitude = sanitizeCoordinate(CoordinateParser.parseLatitude(dto.latitude()));
		double longitude = sanitizeCoordinate(CoordinateParser.parseLongitude(dto.longitude()));

		Airport.Coordinates coordinates = new Airport.Coordinates(latitude, longitude);

		Airport.Location location = new Airport.Location(
			StringUtils.defaultString(dto.city()),
			StringUtils.defaultString(dto.state()),
			StringUtils.defaultString(dto.region()),
			coordinates
		);

		int elevation = safelyParseInt(dto.elevation());
		boolean hasTower = "Y".equalsIgnoreCase(dto.controlTower());

		return new Airport(
			StringUtils.defaultIfBlank(dto.icaoIdent(), expectedIcao),
			StringUtils.defaultString(dto.faaIdent()),
			StringUtils.defaultString(dto.faaIdent()),
			StringUtils.defaultString(dto.facilityName()),
			location,
			elevation,
			hasTower,
			StringUtils.defaultString(dto.ownership()),
			StringUtils.defaultString(dto.status())
		);
	}

	private static double sanitizeCoordinate(double value) {
		return Double.isFinite(value) ? value : 0.0d;
	}

	private static int safelyParseInt(String value) {
		try {
			return value != null ? Integer.parseInt(value) : 0;
		}
		catch (NumberFormatException ex) {
			return 0;
		}
	}

	private static Throwable unwrap(Throwable throwable) {
		Throwable current = throwable;
		while (current instanceof CompletionException || current instanceof ExecutionException) {
			if (current.getCause() == null) {
				break;
			}
			current = current.getCause();
		}
		return current;
	}
}

