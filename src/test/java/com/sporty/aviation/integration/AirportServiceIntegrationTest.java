package com.sporty.aviation.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockserver.client.MockServerClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MockServerContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import com.sporty.aviation.dto.api.AirportResponse;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AirportServiceIntegrationTest {

	private static final DockerImageName MOCKSERVER_IMAGE = DockerImageName.parse("mockserver/mockserver:5.15.0");

	@Container
	static final MockServerContainer mockServer = new MockServerContainer(MOCKSERVER_IMAGE);

	@LocalServerPort
	private int port;

	@Autowired
	private TestRestTemplate restTemplate;

	private MockServerClient mockServerClient;

	@DynamicPropertySource
	static void overrideProperties(DynamicPropertyRegistry registry) {
		registry.add("aviation.provider.base-url", mockServer::getEndpoint);
	}

	@BeforeEach
	void setUp() {
		mockServerClient = new MockServerClient(mockServer.getHost(), mockServer.getServerPort());
		mockServerClient.reset();
	}

	@Test
	void shouldReturnAirportDetailsFromUpstream() {
		mockServerClient.when(
			request()
				.withMethod("GET")
				.withPath("/airports")
				.withQueryStringParameter("apt", "KJFK")
		).respond(
			response()
				.withStatusCode(200)
				.withHeader("Content-Type", "application/json")
				.withBody("""
					{"KJFK":[{"facility_name":"John F Kennedy International","faa_ident":"JFK","icao_ident":"KJFK","region":"AEA","state":"NY","city":"New York","latitude":"40-38-23.7400N","longitude":"073-46-43.2930W","elevation":"13","control_tower":"Y","ownership":"PU","status":"O"}]}
					""")
		);

		ResponseEntity<AirportResponse> response = restTemplate.getForEntity(url("/api/v1/airports/KJFK"), AirportResponse.class);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().name()).isEqualTo("John F Kennedy International");
		assertThat(response.getBody().location().coordinates().latitude()).isCloseTo(40.639928, within(0.00001));
	}

	@Test
	void shouldReturn404WhenUpstreamHasNoData() {
		mockServerClient.when(
			request()
				.withMethod("GET")
				.withPath("/airports")
				.withQueryStringParameter("apt", "ZZZZ")
		).respond(
			response()
				.withStatusCode(404)
				.withHeader("Content-Type", "application/json")
				.withBody("{\"message\":\"\"}")
		);

		ResponseEntity<String> response = restTemplate.getForEntity(url("/api/v1/airports/ZZZZ"), String.class);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
		assertThat(response.getBody()).contains("AIRPORT_NOT_FOUND");
	}

	private String url(String path) {
		return "http://localhost:%d%s".formatted(port, path);
	}

	private static org.assertj.core.data.Offset<Double> within(double tolerance) {
		return org.assertj.core.data.Offset.offset(tolerance);
	}
}

