package com.sporty.aviation.observability;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Simple CloudWatch publisher that logs structured events.
 *
 * Using DEBUG level keeps the noise out of production logs but still makes the
 * instrumentation visible during development and reviews.
 */
public class LoggingCloudWatchMetricsPublisher implements CloudWatchMetricsPublisher {

	private static final Logger log = LoggerFactory.getLogger(LoggingCloudWatchMetricsPublisher.class);

	@Override
	public void publishCounter(String metricName, double delta, Map<String, String> dimensions) {
		log.debug("CloudWatch counter event metric={} delta={} dimensions={}", metricName, delta, dimensions);
	}

	@Override
	public void publishGauge(String metricName, double value, Map<String, String> dimensions) {
		log.debug("CloudWatch gauge event metric={} value={} dimensions={}", metricName, value, dimensions);
	}
}

