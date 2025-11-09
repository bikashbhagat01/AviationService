package com.sporty.aviation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.sporty.aviation.config.AviationApiProperties;

/**
 * Entry point for the Airport Service application.
 *
 * We only enable configuration properties here to keep bootstrapping thin; all
 * other beans live in dedicated configuration classes so they remain testable
 * and replaceable.
 */
@SpringBootApplication
@EnableConfigurationProperties(AviationApiProperties.class)
public class AirportServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AirportServiceApplication.class, args);
	}

}
