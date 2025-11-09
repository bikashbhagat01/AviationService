package com.sporty.aviation.domain.model;

import org.apache.commons.lang3.Validate;

public record Airport(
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

	public Airport {
		Validate.notNull(icaoCode, "icaoCode must not be null");
		Validate.notNull(name, "name must not be null");
		Validate.notNull(location, "location must not be null");
		Validate.notNull(ownership, "ownership must not be null");
		Validate.notNull(status, "status must not be null");
	}

	public record Location(
		String city,
		String state,
		String region,
		Coordinates coordinates
	) {
		public Location {
			Validate.notNull(city, "city must not be null");
			Validate.notNull(state, "state must not be null");
			Validate.notNull(coordinates, "coordinates must not be null");
		}
	}

	public record Coordinates(double latitude, double longitude) {
	}
}

