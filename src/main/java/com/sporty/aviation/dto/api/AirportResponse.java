package com.sporty.aviation.dto.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sporty.aviation.domain.model.Airport;

/**
 * Payload returned to API consumers when an airport lookup succeeds.
 *
 * Using a record keeps the contract immutable and concise while still playing
 * nicely with Jackson.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record AirportResponse(
	String icaoCode,
	String iataCode,
	String faaCode,
	String name,
	Location location,
	int elevationFeet,
	boolean controlTower,
	String ownership,
	String status
) {

	public static AirportResponse from(Airport airport) {
		return new AirportResponse(
			airport.icaoCode(),
			airport.iataCode(),
			airport.faaCode(),
			airport.name(),
			new Location(
				airport.location().city(),
				airport.location().state(),
				airport.location().region(),
				new Coordinates(
					airport.location().coordinates().latitude(),
					airport.location().coordinates().longitude()
				)
			),
			airport.elevationFeet(),
			airport.controlTower(),
			airport.ownership(),
			airport.status()
		);
	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	public record Location(
		String city,
		String state,
		String region,
		Coordinates coordinates
	) {
	}

	public record Coordinates(double latitude, double longitude) {
	}
}

