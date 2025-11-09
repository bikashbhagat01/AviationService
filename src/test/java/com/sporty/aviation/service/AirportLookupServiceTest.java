package com.sporty.aviation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sporty.aviation.domain.exception.AirportNotFoundException;
import com.sporty.aviation.domain.model.Airport;
import com.sporty.aviation.domain.port.AirportDataProvider;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

@ExtendWith(MockitoExtension.class)
class AirportLookupServiceTest {

	@Mock
	private AirportDataProvider airportDataProvider;

	private SimpleMeterRegistry meterRegistry;

	private AirportLookupService service;

	@BeforeEach
	void setUp() {
		meterRegistry = new SimpleMeterRegistry();
		service = new AirportLookupService(airportDataProvider, meterRegistry);
	}

	@Test
	void returnsAirportWhenFoundAndNormalizesInput() {
		Airport airport = new Airport(
			"KJFK",
			"JFK",
			"JFK",
			"John F Kennedy International",
			new Airport.Location("New York", "NY", "AEA", new Airport.Coordinates(40.0, -73.0)),
			10,
			true,
			"PU",
			"O"
		);

		when(airportDataProvider.findByIcao("KJFK")).thenReturn(Optional.of(airport));

		Airport result = service.getAirportByIcao("kjfk");

		assertThat(result).isSameAs(airport);
		assertThat(meterRegistry.get("airport.lookup.latency").timer().count()).isEqualTo(1);
		verify(airportDataProvider).findByIcao("KJFK");
	}

	@Test
	void throwsWhenAirportNotFound() {
		when(airportDataProvider.findByIcao("KSEA")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.getAirportByIcao("KSEA"))
			.isInstanceOf(AirportNotFoundException.class)
			.hasMessageContaining("KSEA");

		assertThat(meterRegistry.get("airport.lookup.latency").timer().count()).isEqualTo(1);
	}
}

