package com.sporty.aviation.observability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.actuate.health.Health;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;

@ExtendWith(MockitoExtension.class)
class AviationApiHealthIndicatorTest {

	@Mock
	private CircuitBreaker circuitBreaker;

	@Mock
	private CircuitBreaker.Metrics metrics;

	private AviationApiHealthIndicator healthIndicator;

	@BeforeEach
	void setUp() {
		healthIndicator = new AviationApiHealthIndicator(circuitBreaker);
	}

	@Test
	@DisplayName("Reports UP when circuit breaker is closed")
	void reportsUpWhenCircuitBreakerClosed() {
		when(circuitBreaker.getState()).thenReturn(CircuitBreaker.State.CLOSED);

		Health health = healthIndicator.health();

		assertThat(health.getStatus().getCode()).isEqualTo("UP");
		assertThat(health.getDetails()).containsEntry("state", CircuitBreaker.State.CLOSED);
	}

	@Test
	@DisplayName("Reports DEGRADED when circuit breaker is half-open")
	void reportsDegradedWhenCircuitBreakerHalfOpen() {
		when(circuitBreaker.getState()).thenReturn(CircuitBreaker.State.HALF_OPEN);
		when(circuitBreaker.getMetrics()).thenReturn(metrics);
		when(metrics.getNumberOfBufferedCalls()).thenReturn(3);

		Health health = healthIndicator.health();

		assertThat(health.getStatus().getCode()).isEqualTo("DEGRADED");
		assertThat(health.getDetails()).containsEntry("state", CircuitBreaker.State.HALF_OPEN);
		assertThat(health.getDetails()).containsEntry("remainingAttempts", 3);
	}

	@Test
	@DisplayName("Reports DOWN when circuit breaker is open")
	void reportsDownWhenCircuitBreakerOpen() {
		when(circuitBreaker.getState()).thenReturn(CircuitBreaker.State.OPEN);
		when(circuitBreaker.getMetrics()).thenReturn(metrics);
		when(metrics.getFailureRate()).thenReturn(75.5f);

		Health health = healthIndicator.health();

		assertThat(health.getStatus().getCode()).isEqualTo("DOWN");
		assertThat(health.getDetails()).containsEntry("state", CircuitBreaker.State.OPEN);
		assertThat(health.getDetails()).containsEntry("failureRate", 75.5f);
	}
}

