package com.sporty.aviation.domain.exception;

public class AirportNotFoundException extends RuntimeException {

	private final String icaoCode;

	public AirportNotFoundException(String icaoCode) {
		super("Airport with ICAO code %s was not found".formatted(icaoCode));
		this.icaoCode = icaoCode;
	}

	public String getIcaoCode() {
		return icaoCode;
	}
}

