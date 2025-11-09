package com.sporty.aviation.client.support;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility for parsing the degrees-minutes-seconds coordinate format returned by
 * AviationAPI into decimal degrees.
 */
public final class CoordinateParser {

	private static final Pattern DMS_PATTERN = Pattern.compile("(\\d+)-(\\d+)-(\\d+(?:\\.\\d+)?)([NSEW])", Pattern.CASE_INSENSITIVE);

	private CoordinateParser() {
	}

	public static double parseLatitude(String raw) {
		return parseDms(raw, true);
	}

	public static double parseLongitude(String raw) {
		return parseDms(raw, false);
	}

	private static double parseDms(String raw, boolean latitude) {
		if (raw == null || raw.isBlank()) {
			return Double.NaN;
		}

		Matcher matcher = DMS_PATTERN.matcher(raw.trim().toUpperCase(Locale.US));
		if (!matcher.matches()) {
			return Double.NaN;
		}

		double degrees = Double.parseDouble(matcher.group(1));
		double minutes = Double.parseDouble(matcher.group(2));
		double seconds = Double.parseDouble(matcher.group(3));
		String hemisphere = matcher.group(4);

		double decimal = degrees + (minutes / 60.0) + (seconds / 3600.0);
		if (("S".equals(hemisphere) && latitude) || ("W".equals(hemisphere) && !latitude)) {
			decimal *= -1;
		}
		return decimal;
	}
}

