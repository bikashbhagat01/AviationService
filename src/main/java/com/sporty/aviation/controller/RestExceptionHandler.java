package com.sporty.aviation.controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.sporty.aviation.dto.api.ApiErrorResponse;
import com.sporty.aviation.domain.exception.AirportNotFoundException;
import com.sporty.aviation.domain.exception.UpstreamServiceException;

import jakarta.validation.ConstraintViolationException;

/**
 * Centralised error handling for the public API.
 *
 * Mapping exceptions to structured responses keeps the controller lean and gives
 * clients a predictable contract to reason about.
 */
@RestControllerAdvice
public class RestExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

	/**
	 * Produces a 404 response when the requested airport is not available in the provider.
	 */
	@ExceptionHandler(AirportNotFoundException.class)
	ResponseEntity<ApiErrorResponse> handleAirportNotFound(AirportNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
			.body(ApiErrorResponse.of("AIRPORT_NOT_FOUND", ex.getMessage(), Map.of("icaoCode", ex.getIcaoCode())));
	}

	/**
	 * Produces a 503 response when the upstream provider is unavailable.
	 */
	@ExceptionHandler(UpstreamServiceException.class)
	ResponseEntity<ApiErrorResponse> handleUpstream(UpstreamServiceException ex) {
		log.warn("Upstream service failure for provider {}", ex.getProvider(), ex);
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
			.body(ApiErrorResponse.of("UPSTREAM_UNAVAILABLE", ex.getMessage(), Map.of("provider", ex.getProvider())));
	}

	/**
	 * Produces a 400 response for request validation failures.
	 */
	@ExceptionHandler({ ConstraintViolationException.class, MethodArgumentNotValidException.class, IllegalArgumentException.class })
	ResponseEntity<ApiErrorResponse> handleValidation(Exception ex) {
		return ResponseEntity.badRequest()
			.body(ApiErrorResponse.of("VALIDATION_FAILED", ex.getMessage()));
	}

	/**
	 * Produces a 500 response for unexpected server-side errors.
	 */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiErrorResponse> handleFallback(Exception ex) {
		log.error("Unexpected error", ex);
		return ResponseEntity.internalServerError()
			.body(ApiErrorResponse.of("INTERNAL_ERROR", "An unexpected error occurred"));
	}
}

