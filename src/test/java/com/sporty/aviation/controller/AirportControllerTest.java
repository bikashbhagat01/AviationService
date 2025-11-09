package com.sporty.aviation.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import com.sporty.aviation.domain.exception.AirportNotFoundException;
import com.sporty.aviation.domain.model.Airport;
import com.sporty.aviation.service.AirportLookupService;

@WebMvcTest(controllers = AirportController.class)
class AirportControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private AirportLookupService airportLookupService;

	@Test
	@DisplayName("Returns 200 with airport payload when lookup succeeds")
	void returnsAirportPayload() throws Exception {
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
		when(airportLookupService.getAirportByIcao("KJFK")).thenReturn(airport);

		mockMvc.perform(get("/api/v1/airports/KJFK"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.icaoCode").value("KJFK"))
			.andExpect(jsonPath("$.name").value("John F Kennedy International"))
			.andExpect(jsonPath("$.location.coordinates.latitude").value(40.0))
			.andExpect(jsonPath("$.controlTower").value(true));
	}

	@Test
	@DisplayName("Returns 400 for invalid ICAO code format")
	void returnsBadRequestForInvalidIcao() throws Exception {
		mockMvc.perform(get("/api/v1/airports/ABC1"))
			.andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("Returns 404 when service raises AirportNotFoundException")
	void returnsNotFoundWhenServiceThrows() throws Exception {
		when(airportLookupService.getAirportByIcao("ZZZZ")).thenThrow(new AirportNotFoundException("ZZZZ"));

		mockMvc.perform(get("/api/v1/airports/ZZZZ"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.errorCode").value("AIRPORT_NOT_FOUND"));
	}
}

