package com.sporty.aviation.dto.provider;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Jackson-mapped view of the AviationAPI airport payload.
 *
 * We ignore unknown properties so minor upstream schema changes do not break the
 * deserialisation.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AviationApiAirportDto(
	@JsonProperty("site_number") String siteNumber,
	@JsonProperty("type") String type,
	@JsonProperty("facility_name") String facilityName,
	@JsonProperty("faa_ident") String faaIdent,
	@JsonProperty("icao_ident") String icaoIdent,
	@JsonProperty("region") String region,
	@JsonProperty("state") String state,
	@JsonProperty("state_full") String stateFull,
	@JsonProperty("county") String county,
	@JsonProperty("city") String city,
	@JsonProperty("latitude") String latitude,
	@JsonProperty("longitude") String longitude,
	@JsonProperty("elevation") String elevation,
	@JsonProperty("control_tower") String controlTower,
	@JsonProperty("ownership") String ownership,
	@JsonProperty("status") String status
) {
}

