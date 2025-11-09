package com.sporty.aviation.dto.api;

import java.time.Instant;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Standardised error envelope returned by the REST layer.
 *
 * Includes a timestamp to aid log correlation, an error code for programmatic
 * handling, and optional details for extra context.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiErrorResponse(
	Instant timestamp,
	String errorCode,
	String message,
	Map<String, Object> details
) {

	public static ApiErrorResponse of(String errorCode, String message, Map<String, Object> details) {
		return new ApiErrorResponse(Instant.now(), errorCode, message, details);
	}

	public static ApiErrorResponse of(String errorCode, String message) {
		return of(errorCode, message, Map.of());
	}
}

