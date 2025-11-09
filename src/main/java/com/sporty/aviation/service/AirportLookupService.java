package com.sporty.aviation.service;

import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.sporty.aviation.domain.exception.AirportNotFoundException;
import com.sporty.aviation.domain.model.Airport;
import com.sporty.aviation.domain.port.AirportDataProvider;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

@Service
public class AirportLookupService {

	private static final Logger log = LoggerFactory.getLogger(AirportLookupService.class);

	private final AirportDataProvider airportDataProvider;
	private final MeterRegistry meterRegistry;

	public AirportLookupService(AirportDataProvider airportDataProvider, MeterRegistry meterRegistry) {
		this.airportDataProvider = airportDataProvider;
		this.meterRegistry = meterRegistry;
	}

	/**
	 * Retrieves airport metadata for the supplied ICAO code.
	 *
	 * @param rawIcaoCode ICAO identifier as provided by the caller
	 * @return airport details retrieved from the provider
	 * @throws AirportNotFoundException when the provider does not know the airport
	 * @throws IllegalArgumentException when the code is null/blank
	 */
	public Airport getAirportByIcao(String rawIcaoCode) {
		String icaoCode = normalize(rawIcaoCode);

		Timer.Sample timerSample = Timer.start(meterRegistry);
		try {
		// Delegates lookup to the provider port; timing metrics are recorded here so they cover downstream latency regardless of the implementation.
			Optional<Airport> airport = airportDataProvider.findByIcao(icaoCode);
			return airport.map(found -> {
				log.debug("Lookup success for ICAO {}", icaoCode);
				return found;
			}).orElseThrow(() -> {
				log.info("Lookup miss for ICAO {}", icaoCode);
				return new AirportNotFoundException(icaoCode);
			});
		}
		finally {
			timerSample.stop(meterRegistry.timer("airport.lookup.latency", "provider", "aviationapi"));
		}
	}

	private String normalize(String icaoCode) {
		if (icaoCode == null || icaoCode.isBlank()) {
			throw new IllegalArgumentException("ICAO code must be provided");
		}
		// ICAO codes are case-insensitive; normalising avoids duplicate cache entries once a caching layer is added.
		return icaoCode.trim().toUpperCase(Locale.US);
	}
}

