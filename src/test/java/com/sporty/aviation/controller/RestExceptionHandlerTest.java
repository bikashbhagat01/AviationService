package com.sporty.aviation.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.sporty.aviation.dto.api.ApiErrorResponse;
import com.sporty.aviation.domain.exception.AirportNotFoundException;
import com.sporty.aviation.domain.exception.UpstreamServiceException;

class RestExceptionHandlerTest {

	private final RestExceptionHandler handler = new RestExceptionHandler();

	@Test
	@DisplayName("Maps AirportNotFoundException to 404 with error payload")
	void handlesAirportNotFound() {
		ResponseEntity<ApiErrorResponse> response = handler.handleAirportNotFound(new AirportNotFoundException("KZZZ"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().errorCode()).isEqualTo("AIRPORT_NOT_FOUND");
		assertThat(response.getBody().details()).containsEntry("icaoCode", "KZZZ");
	}

	@Test
	@DisplayName("Maps UpstreamServiceException to 503 with details")
	void handlesUpstreamServiceFailure() {
		UpstreamServiceException exception = new UpstreamServiceException("AviationAPI", "Service unavailable", new RuntimeException("boom"));

		ResponseEntity<ApiErrorResponse> response = handler.handleUpstream(exception);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().errorCode()).isEqualTo("UPSTREAM_UNAVAILABLE");
		assertThat(response.getBody().details()).isEqualTo(Map.of("provider", "AviationAPI"));
	}

	@Test
	@DisplayName("Maps validation exceptions to 400")
	void handlesValidationFailure() {
		ResponseEntity<ApiErrorResponse> response = handler.handleValidation(new IllegalArgumentException("bad input"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().errorCode()).isEqualTo("VALIDATION_FAILED");
	}

	@Test
	@DisplayName("Maps unexpected exceptions to 500")
	void handlesFallback() {
		ResponseEntity<ApiErrorResponse> response = handler.handleFallback(new RuntimeException("boom"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().errorCode()).isEqualTo("INTERNAL_ERROR");
	}
}

