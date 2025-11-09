package com.sporty.aviation.config;

import java.net.URI;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Externalised configuration for the aviation data provider.
 *
 * The nested property groups map directly to the knobs exposed by Resilience4j,
 * keeping the {@link AviationProviderConfiguration} class small and making the
 * settings easy to document in {@code application.yml}.
 */
@ConfigurationProperties(prefix = "aviation.provider")
@Validated
public class AviationApiProperties {

	@NotNull
	private URI baseUrl = URI.create("https://api.aviationapi.com/v1");

	@NotNull
	private Duration connectTimeout = Duration.ofSeconds(2);

	@NotNull
	private Duration readTimeout = Duration.ofSeconds(3);

	private final Resilience resilience = new Resilience();

	public URI getBaseUrl() {
		return baseUrl;
	}

	public void setBaseUrl(URI baseUrl) {
		this.baseUrl = baseUrl;
	}

	public Duration getConnectTimeout() {
		return connectTimeout;
	}

	public void setConnectTimeout(Duration connectTimeout) {
		this.connectTimeout = connectTimeout;
	}

	public Duration getReadTimeout() {
		return readTimeout;
	}

	public void setReadTimeout(Duration readTimeout) {
		this.readTimeout = readTimeout;
	}

	public Resilience getResilience() {
		return resilience;
	}

	public static final class Resilience {
		private final Retry retry = new Retry();
		private final CircuitBreaker circuitBreaker = new CircuitBreaker();
		private final TimeLimiter timeLimiter = new TimeLimiter();

		public Retry getRetry() {
			return retry;
		}

		public CircuitBreaker getCircuitBreaker() {
			return circuitBreaker;
		}

		public TimeLimiter getTimeLimiter() {
			return timeLimiter;
		}
	}

	public static final class Retry {

		@Min(1)
		private int maxAttempts = 3;

		@NotNull
		private Duration waitDuration = Duration.ofMillis(200);

		private double jitterFactor = 0.2;

		public int getMaxAttempts() {
			return maxAttempts;
		}

		public void setMaxAttempts(int maxAttempts) {
			this.maxAttempts = maxAttempts;
		}

		public Duration getWaitDuration() {
			return waitDuration;
		}

		public void setWaitDuration(Duration waitDuration) {
			this.waitDuration = waitDuration;
		}

		public double getJitterFactor() {
			return jitterFactor;
		}

		public void setJitterFactor(double jitterFactor) {
			this.jitterFactor = jitterFactor;
		}
	}

	public static final class CircuitBreaker {

		@Min(1)
		private int slidingWindowSize = 20;

		@Min(1)
		private int minimumNumberOfCalls = 10;

		private float failureRateThreshold = 50.0f;

		@NotNull
		private Duration waitDurationInOpenState = Duration.ofSeconds(30);

		@NotNull
		private Duration slowCallDurationThreshold = Duration.ofSeconds(2);

		private float slowCallRateThreshold = 50.0f;

		public int getSlidingWindowSize() {
			return slidingWindowSize;
		}

		public void setSlidingWindowSize(int slidingWindowSize) {
			this.slidingWindowSize = slidingWindowSize;
		}

		public int getMinimumNumberOfCalls() {
			return minimumNumberOfCalls;
		}

		public void setMinimumNumberOfCalls(int minimumNumberOfCalls) {
			this.minimumNumberOfCalls = minimumNumberOfCalls;
		}

		public float getFailureRateThreshold() {
			return failureRateThreshold;
		}

		public void setFailureRateThreshold(float failureRateThreshold) {
			this.failureRateThreshold = failureRateThreshold;
		}

		public Duration getWaitDurationInOpenState() {
			return waitDurationInOpenState;
		}

		public void setWaitDurationInOpenState(Duration waitDurationInOpenState) {
			this.waitDurationInOpenState = waitDurationInOpenState;
		}

		public Duration getSlowCallDurationThreshold() {
			return slowCallDurationThreshold;
		}

		public void setSlowCallDurationThreshold(Duration slowCallDurationThreshold) {
			this.slowCallDurationThreshold = slowCallDurationThreshold;
		}

		public float getSlowCallRateThreshold() {
			return slowCallRateThreshold;
		}

		public void setSlowCallRateThreshold(float slowCallRateThreshold) {
			this.slowCallRateThreshold = slowCallRateThreshold;
		}
	}

	public static final class TimeLimiter {

		@NotNull
		private Duration timeoutDuration = Duration.ofSeconds(3);

		public Duration getTimeoutDuration() {
			return timeoutDuration;
		}

		public void setTimeoutDuration(Duration timeoutDuration) {
			this.timeoutDuration = timeoutDuration;
		}
	}
}

