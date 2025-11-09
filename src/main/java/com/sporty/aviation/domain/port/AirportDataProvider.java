package com.sporty.aviation.domain.port;

import java.util.Optional;

import com.sporty.aviation.domain.model.Airport;

public interface AirportDataProvider {

	Optional<Airport> findByIcao(String icaoCode);
}

