package com.scout.shared;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Needs a real server, because Tomcat reads the parameters and MockMvc skips it. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class UnreadableParametersTests {

	@LocalServerPort
	private int port;

	@Test
	void badlyEncodedParametersReturn400() throws Exception {
		try (var client = HttpClient.newHttpClient()) {
			var address = URI.create("http://localhost:" + port + "/api/companies?search=%ff");

			var response = client.send(HttpRequest.newBuilder(address).build(), BodyHandlers.ofString());

			assertThat(response.statusCode()).isEqualTo(400);
			assertThat(response.headers().firstValue("Content-Type")).contains("application/problem+json");
		}
	}

}
