package com.sporty.aviation.client.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CoordinateParserTest {

	@Test
	@DisplayName("parseLatitude converts DMS to decimal degrees")
	void parseLatitudeConvertsDmsToDecimal() {
		double latitude = CoordinateParser.parseLatitude("40-38-23.7400N");

		assertThat(latitude).isCloseTo(40.639928, byLessThan(0.00001));
	}

	@Test
	@DisplayName("parseLongitude converts DMS to decimal degrees with negative hemisphere")
	void parseLongitudeConvertsDmsToDecimal() {
		double longitude = CoordinateParser.parseLongitude("073-46-43.2930W");

		assertThat(longitude).isCloseTo(-73.7786925, byLessThan(0.00001));
	}

	@Test
	@DisplayName("parseLatitude returns NaN for malformed input")
	void parseLatitudeGracefullyHandlesInvalidInput() {
		double latitude = CoordinateParser.parseLatitude("invalid");

		assertThat(latitude).isNaN();
	}

	private static org.assertj.core.data.Offset<Double> byLessThan(double tolerance) {
		return org.assertj.core.data.Offset.offset(tolerance);
	}
}

