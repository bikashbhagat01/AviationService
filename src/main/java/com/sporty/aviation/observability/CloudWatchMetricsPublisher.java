package com.sporty.aviation.observability;

import java.util.Map;

/**
 * Abstraction that mimics the contract of a CloudWatch metrics publisher.
 *
 * In production this could be backed by the AWS SDK. For this exercise we keep the
 * implementation lightweight and log-friendly.
 *
 * @see LoggingCloudWatchMetricsPublisher
 */
public interface CloudWatchMetricsPublisher {

	void publishCounter(String metricName, double delta, Map<String, String> dimensions);

	void publishGauge(String metricName, double value, Map<String, String> dimensions);
}

