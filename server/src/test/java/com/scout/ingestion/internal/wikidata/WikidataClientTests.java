package com.scout.ingestion.internal.wikidata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

class WikidataClientTests {

	private HttpServer server;

	private WikidataClient client;

	private int status = 200;

	private String response;

	private String receivedQuery;

	@BeforeEach
	void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/", exchange -> {
			receivedQuery = URLDecoder.decode(new String(exchange.getRequestBody().readAllBytes(),
					StandardCharsets.UTF_8), StandardCharsets.UTF_8);
			byte[] body = response.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/sparql-results+json");
			exchange.sendResponseHeaders(status, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		server.start();
		client = new WikidataClient("http://localhost:" + server.getAddress().getPort());
	}

	@AfterEach
	void stopServer() {
		server.stop(0);
	}

	@Test
	void readsCompanies() {
		response = """
				{"head": {"vars": ["company"]}, "results": {"bindings": [{
					"company": {"type": "uri", "value": "http://www.wikidata.org/entity/Q1"},
					"nameEn": {"type": "literal", "value": "Lumipay", "xml:lang": "en"},
					"nameMul": {"type": "literal", "value": "Other name"},
					"website": {"type": "uri", "value": "https://lumipay.com"},
					"foundedYear": {"type": "literal", "value": "2020"},
					"countryCodes": {"type": "literal", "value": "FR|DE"},
					"cities": {"type": "literal", "value": "http://www.wikidata.org/entity/Q64"},
					"types": {"type": "literal", "value": ""}
				}, {
					"company": {"type": "uri", "value": "http://www.wikidata.org/entity/Q2"},
					"nameMul": {"type": "literal", "value": "Bright\\u0000bot"}
				}]}}""";

		List<WikidataCompany> companies = client.fetchCompanies();

		assertThat(companies.getFirst()).isEqualTo(new WikidataCompany("Q1", "Lumipay", null, "https://lumipay.com",
				null, null, "2020", List.of("DE", "FR"), List.of("Q64"), null, null));
		assertThat(companies.getLast().name()).isEqualTo("Brightbot");
		assertThat(receivedQuery).contains("(wd:Q219 \"BG\")").doesNotContain("{countries}");
	}

	@Test
	void asksForTheGivenCities() {
		response = """
				{"results": {"bindings": [{
					"city": {"type": "uri", "value": "http://www.wikidata.org/entity/Q64"},
					"nameEn": {"type": "literal", "value": "Berlin"},
					"countryCode": {"type": "literal", "value": "DE"},
					"position": {"type": "literal", "value": "POINT(13.4 52.5)"}
				}]}}""";

		assertThat(client.fetchCities(List.of("Q64", "Q472")))
				.containsExactly(new WikidataCity("Q64", "Berlin", "DE", "POINT(13.4 52.5)"));
		assertThat(receivedQuery).contains("wd:Q64 wd:Q472").doesNotContain("{cities}");
	}

	@Test
	void failsWhenTheServiceReportsAnError() {
		status = 429;
		response = "{\"exception\": \"Operation timed out\"}";

		assertThatThrownBy(client::fetchCompanies).isInstanceOf(RestClientException.class);
	}

	@Test
	void failsWhenTheResponseIsIncomplete() {
		response = "{\"results\": {\"bindings\": [{\"company\": ";

		assertThatThrownBy(client::fetchCompanies).isInstanceOf(RestClientException.class);
	}

}
