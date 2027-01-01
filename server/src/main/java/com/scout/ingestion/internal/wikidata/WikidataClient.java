package com.scout.ingestion.internal.wikidata;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

@Component
public class WikidataClient {

	private static final MediaType SPARQL_JSON = MediaType.valueOf("application/sparql-results+json");

	private final RestClient http;

	WikidataClient(@Value("${scout.ingestion.wikidata-url}") String url) {
		var requests = new SimpleClientHttpRequestFactory();
		requests.setConnectTimeout(Duration.ofSeconds(10));
		requests.setReadTimeout(Duration.ofSeconds(60));
		this.http = RestClient.builder().baseUrl(url).requestFactory(requests).build();
	}

	public List<WikidataCompany> fetchCompanies() {
		String query = readQuery("companies.rq").replace("{countries}", WikidataCountries.asQueryValues());
		return run(query).stream()
				.map(row -> new WikidataCompany(id(row, "company"), name(row), text(row, "description"),
						text(row, "website"), text(row, "logo"), text(row, "linkedin"), text(row, "foundedYear"),
						list(row, "countryCodes"), list(row, "cities").stream().map(WikidataClient::idOf).sorted().toList(),
						text(row, "types"), text(row, "industries")))
				.toList();
	}

	public List<WikidataCity> fetchCities(Collection<String> ids) {
		String query = readQuery("cities.rq")
				.replace("{countries}", WikidataCountries.asQueryValues())
				.replace("{cities}", ids.stream().map(id -> "wd:" + id).collect(Collectors.joining(" ")));
		return run(query).stream()
				.map(row -> new WikidataCity(id(row, "city"), name(row), text(row, "countryCode"),
						text(row, "position")))
				.toList();
	}

	private List<Map<String, SparqlResponse.Value>> run(String query) {
		var form = new LinkedMultiValueMap<String, String>();
		form.add("query", query);
		SparqlResponse response = http.post()
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.accept(SPARQL_JSON)
				.body(form)
				.retrieve()
				.body(SparqlResponse.class);
		if (response == null || response.results() == null || response.results().bindings() == null) {
			throw new IllegalStateException("Wikidata returned no results");
		}
		return response.results().bindings();
	}

	private static String readQuery(String file) {
		try {
			return new ClassPathResource("wikidata/" + file).getContentAsString(StandardCharsets.UTF_8);
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private static String name(Map<String, SparqlResponse.Value> row) {
		String english = text(row, "nameEn");
		return english != null ? english : text(row, "nameMul");
	}

	private static String id(Map<String, SparqlResponse.Value> row, String column) {
		return idOf(text(row, column));
	}

	private static String idOf(String address) {
		return address.substring(address.lastIndexOf('/') + 1);
	}

	private static List<String> list(Map<String, SparqlResponse.Value> row, String column) {
		String values = text(row, column);
		return values == null ? List.of() : Arrays.stream(values.split("\\|")).sorted().toList();
	}

	private static String text(Map<String, SparqlResponse.Value> row, String column) {
		SparqlResponse.Value value = row.get(column);
		if (value == null || value.value() == null) {
			return null;
		}
		String text = value.value().replace("\0", "").strip();
		return text.isEmpty() ? null : text;
	}

}
