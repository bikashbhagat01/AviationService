package com.sporty.aviation.observability;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.Status;
import org.springframework.stereotype.Component;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;

/**
 * Health indicator that reports the upstream provider status based on the circuit
 * breaker state. This avoids pinging the provider just to populate health checks.
 */
@Component
public class AviationApiHealthIndicator implements HealthIndicator {

	private final CircuitBreaker circuitBreaker;

	public AviationApiHealthIndicator(CircuitBreaker aviationCircuitBreaker) {
		this.circuitBreaker = aviationCircuitBreaker;
	}

	/**
	 * Reports the health state derived from the circuit breaker guarding the provider.
	 */
	@Override
	public Health health() {
		CircuitBreaker.State state = circuitBreaker.getState();

		switch (state) {
			case CLOSED:
				return Health.up()
					.withDetail("state", state)
					.build();
			case HALF_OPEN:
				return Health.status(new Status("DEGRADED"))
					.withDetail("state", state)
					.withDetail("remainingAttempts", circuitBreaker.getMetrics().getNumberOfBufferedCalls())
					.build();
			case OPEN:
			default:
				return Health.down()
					.withDetail("state", state)
					.withDetail("failureRate", circuitBreaker.getMetrics().getFailureRate())
					.build();
		}
	}
}

