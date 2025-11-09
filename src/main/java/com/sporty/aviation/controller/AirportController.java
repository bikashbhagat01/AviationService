package com.sporty.aviation.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sporty.aviation.dto.api.AirportResponse;
import com.sporty.aviation.service.AirportLookupService;

import jakarta.validation.constraints.Pattern;
import io.micrometer.core.annotation.Timed;

/**
 * HTTP façade for airport lookups.
 *
 * Validation is intentionally strict (4 alphabetic characters) so bad requests
 * never reach the provider adapter and we can return fast failures to clients.
 */
@RestController
@RequestMapping("/api/v1/airports")
@Validated
public class AirportController {

	private final AirportLookupService airportLookupService;

	public AirportController(AirportLookupService airportLookupService) {
		this.airportLookupService = airportLookupService;
	}

	/**
	 * Returns airport details for the requested ICAO code.
	 *
	 * @param icaoCode four-letter ICAO identifier validated by the constraint
	 * @return airport response payload
	 */
	@GetMapping("/{icaoCode}")
	@Timed(value = "airport.lookup.http", description = "Time taken to process airport lookup requests", percentiles = { 0.5, 0.95 })
	public ResponseEntity<AirportResponse> getAirportByIcao(
		@PathVariable
		@Pattern(regexp = "^[A-Za-z]{4}$", message = "ICAO code must be four alphabetic characters")
		String icaoCode
	) {
		return ResponseEntity.ok(AirportResponse.from(airportLookupService.getAirportByIcao(icaoCode)));
	}
}

