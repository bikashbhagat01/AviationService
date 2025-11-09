package com.sporty.aviation.config;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import com.sporty.aviation.observability.CloudWatchMetricsPublisher;
import com.sporty.aviation.observability.LoggingCloudWatchMetricsPublisher;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedRetryMetrics;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Wiring for the outbound AviationAPI client.
 *
 * All provider-specific beans live here so we can swap the provider by replacing
 * this configuration (or creating a profile-specific variant) without touching
 * the rest of the system.
 */
@Configuration
public class AviationProviderConfiguration {

	public static final String AVIATION_API = "aviationApi";

	@Bean
	RestClient aviationApiRestClient(RestClient.Builder builder, AviationApiProperties properties) {
		// RestClient is kept stateless; timeouts are configured via the request factory.
		return builder
			.baseUrl(properties.getBaseUrl().toString())
			.requestFactory(aviationHttpRequestFactory(properties))
			.build();
	}

	private ClientHttpRequestFactory aviationHttpRequestFactory(AviationApiProperties properties) {
		HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory();
		factory.setConnectTimeout((int) properties.getConnectTimeout().toMillis());
		factory.setReadTimeout((int) properties.getReadTimeout().toMillis());
		return factory;
	}

	@Bean
	CloudWatchMetricsPublisher cloudWatchMetricsPublisher() {
		// In production this would delegate to an AWS SDK client; for the exercise we
		// log structured events so reviewers can see the integration points.
		return new LoggingCloudWatchMetricsPublisher();
	}

	@Bean
	CircuitBreaker aviationCircuitBreaker(
		AviationApiProperties properties,
		MeterRegistry meterRegistry,
		CloudWatchMetricsPublisher metricsPublisher
	) {
		AviationApiProperties.CircuitBreaker configProperties = properties.getResilience().getCircuitBreaker();

		CircuitBreakerConfig circuitBreakerConfig = CircuitBreakerConfig.custom()
			.slidingWindowSize(configProperties.getSlidingWindowSize())
			.minimumNumberOfCalls(configProperties.getMinimumNumberOfCalls())
			.failureRateThreshold(configProperties.getFailureRateThreshold())
			.waitDurationInOpenState(configProperties.getWaitDurationInOpenState())
			.slowCallRateThreshold(configProperties.getSlowCallRateThreshold())
			.slowCallDurationThreshold(configProperties.getSlowCallDurationThreshold())
			.build();

		CircuitBreakerRegistry registry = CircuitBreakerRegistry.of(circuitBreakerConfig);
		TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(registry).bindTo(meterRegistry);

		CircuitBreaker circuitBreaker = registry.circuitBreaker(AVIATION_API);
		circuitBreaker.getEventPublisher()
			.onSuccess(event -> metricsPublisher.publishCounter("AviationApiCircuitBreakerSuccess", 1, Map.of(
				"state", circuitBreaker.getState().name()
			)))
			.onError(event -> metricsPublisher.publishCounter("AviationApiCircuitBreakerError", 1, Map.of(
				"state", circuitBreaker.getState().name(),
				"kind", event.getThrowable().getClass().getSimpleName()
			)))
			.onStateTransition(event -> metricsPublisher.publishCounter("AviationApiCircuitBreakerTransition", 1, Map.of(
				"previousState", event.getStateTransition().getFromState().name(),
				"newState", event.getStateTransition().getToState().name()
			)));

		return circuitBreaker;
	}

	@Bean
	Retry aviationRetry(
		AviationApiProperties properties,
		MeterRegistry meterRegistry,
		CloudWatchMetricsPublisher metricsPublisher
	) {
		AviationApiProperties.Retry configProperties = properties.getResilience().getRetry();

		RetryConfig retryConfig = RetryConfig.custom()
			.maxAttempts(configProperties.getMaxAttempts())
			.waitDuration(configProperties.getWaitDuration())
			.failAfterMaxAttempts(true)
			.build();

		RetryRegistry registry = RetryRegistry.of(retryConfig);
		TaggedRetryMetrics.ofRetryRegistry(registry).bindTo(meterRegistry);

		Retry retry = registry.retry(AVIATION_API);
		retry.getEventPublisher()
			.onRetry(event -> metricsPublisher.publishCounter("AviationApiRetryAttempt", 1, Map.of(
				"number", String.valueOf(event.getNumberOfRetryAttempts()),
				"exception", event.getLastThrowable() != null ? event.getLastThrowable().getClass().getSimpleName() : "unknown"
			)))
			.onError(event -> metricsPublisher.publishCounter("AviationApiRetryFailure", 1, Map.of(
				"attempts", String.valueOf(event.getNumberOfRetryAttempts())
			)))
			.onSuccess(event -> metricsPublisher.publishCounter("AviationApiRetrySuccess", 1, Map.of(
				"attempts", String.valueOf(event.getNumberOfRetryAttempts())
			)));

		return retry;
	}

	@Bean
	TimeLimiter aviationTimeLimiter(AviationApiProperties properties) {
		Duration timeoutDuration = properties.getResilience().getTimeLimiter().getTimeoutDuration();

		TimeLimiterConfig config = TimeLimiterConfig.custom()
			.timeoutDuration(timeoutDuration)
			.cancelRunningFuture(true)
			.build();

		TimeLimiterRegistry registry = TimeLimiterRegistry.of(config);
		return registry.timeLimiter(AVIATION_API);
	}

	@Bean(destroyMethod = "shutdown")
	ExecutorService aviationApiExecutorService(AviationApiProperties properties) {
		// TimeLimiter requires an executor; we align the pool size with the circuit
		// breaker window so that enough concurrent calls are allowed when the breaker
		// is half-open.
		int poolSize = Math.max(4, properties.getResilience().getCircuitBreaker().getMinimumNumberOfCalls());
		return Executors.newFixedThreadPool(poolSize);
	}
}

