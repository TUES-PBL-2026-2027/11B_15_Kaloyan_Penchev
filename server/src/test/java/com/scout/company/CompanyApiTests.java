package com.scout.company;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.annotation.Transactional;

/** Calls the endpoints like a client would. Every test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CompanyApiTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID berlin;

	private UUID alphaPay;

	private UUID hidden;

	@BeforeEach
	void createCompanies() {
		berlin = insertCity("Berlin", "DE");
		UUID sofia = insertCity("Sofia", "BG");
		UUID oslo = insertCity("Oslo", "NO");
		alphaPay = insertCompany("AlphaPay", 2020, "DE", berlin, "FINTECH", "AI");
		insertCompany("Betabot", 2024, "DE", berlin, "AI");
		insertCompany("Gamma 100%", 2022, "BG", sofia, "EDUCATION");
		insertCompany("Delta", 2022, "FR", null);
		hidden = insertCompany("Hidden AI", 2025, "NO", oslo, "AI");
		jdbc.update("UPDATE companies SET is_hidden = TRUE WHERE id = ?", hidden);
	}

	@Test
	void feedShowsVisibleCompaniesNewestFirstThenByName() throws Exception {
		call("/api/companies")
				.andExpect(names("Betabot", "Delta", "Gamma 100%", "AlphaPay"))
				.andExpect(jsonPath("$.totalItems").value(4));
	}

	@Test
	void feedReturnsWhatACardNeeds() throws Exception {
		call("/api/companies?search=alphapay")
				.andExpect(jsonPath("$.items[0].id").value(alphaPay.toString()))
				.andExpect(jsonPath("$.items[0].foundedYear").value(2020))
				.andExpect(jsonPath("$.items[0].country.code").value("DE"))
				.andExpect(jsonPath("$.items[0].country.name").value("Germany"))
				.andExpect(jsonPath("$.items[0].city.name").value("Berlin"))
				.andExpect(jsonPath("$.items[0].sectors[*].code", contains("AI", "FINTECH")))
				.andExpect(jsonPath("$.items[0].websiteUrl").doesNotExist());
	}

	@Test
	void feedIsSplitIntoPages() throws Exception {
		call("/api/companies?page=1&size=3")
				.andExpect(names("AlphaPay"))
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.size").value(3))
				.andExpect(jsonPath("$.totalItems").value(4))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void searchFindsAnyPartOfANameIgnoringCase() throws Exception {
		call("/api/companies?search=BOT").andExpect(names("Betabot"));
	}

	@Test
	void searchTreatsWildcardsAsOrdinaryCharacters() throws Exception {
		mvc.perform(get("/api/companies").param("search", "%")).andExpect(names("Gamma 100%"));
		mvc.perform(get("/api/companies").param("search", "_")).andExpect(jsonPath("$.items", hasSize(0)));
	}

	@Test
	void valuesOfOneFilterMeanOr() throws Exception {
		call("/api/companies?sector=EDUCATION&sector=FINTECH").andExpect(names("Gamma 100%", "AlphaPay"));
		call("/api/companies?country=BG&country=FR").andExpect(names("Delta", "Gamma 100%"));
	}

	@Test
	void aCompanyMatchingTwoSectorsAppearsOnce() throws Exception {
		call("/api/companies?sector=AI&sector=FINTECH")
				.andExpect(names("Betabot", "AlphaPay"))
				.andExpect(jsonPath("$.totalItems").value(2));
	}

	@Test
	void differentFiltersMeanAnd() throws Exception {
		call("/api/companies?sector=AI&country=DE&search=alpha").andExpect(names("AlphaPay"));
		call("/api/companies?sector=EDUCATION&country=DE").andExpect(jsonPath("$.items", hasSize(0)));
	}

	@Test
	void feedCanBeFilteredByCity() throws Exception {
		call("/api/companies?cityId=" + berlin).andExpect(names("Betabot", "AlphaPay"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "page=-1", "page=100001", "size=0", "size=101", "page=abc", "sector=UNKNOWN", "country=RU",
			"cityId=abc" })
	void invalidParametersReturn400(String parameter) throws Exception {
		mvc.perform(get("/api/companies?" + parameter))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void searchWithANullCharacterReturns400() throws Exception {
		mvc.perform(get("/api/companies").param("search", "a\0b")).andExpect(status().isBadRequest());
	}

	@Test
	void companiesWithoutAFoundingYearComeLast() throws Exception {
		insertCompany("Aaa", null, "DE", null);

		call("/api/companies").andExpect(names("Betabot", "Delta", "Gamma 100%", "AlphaPay", "Aaa"));
	}

	@Test
	void companyPageShowsTheLinks() throws Exception {
		call("/api/companies/" + alphaPay)
				.andExpect(jsonPath("$.name").value("AlphaPay"))
				.andExpect(jsonPath("$.websiteUrl").value("https://example.com"))
				.andExpect(jsonPath("$.city.id").value(berlin.toString()));
	}

	@Test
	void hiddenAndUnknownCompaniesReturn404() throws Exception {
		for (UUID id : new UUID[] { hidden, UUID.randomUUID() }) {
			mvc.perform(get("/api/companies/" + id))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.detail").value("Company not found"));
		}
	}

	@Test
	void citiesCountOnlyVisibleCompanies() throws Exception {
		call("/api/cities")
				.andExpect(jsonPath("$[*].name", contains("Berlin", "Sofia")))
				.andExpect(jsonPath("$[*].companyCount", contains(2, 1)))
				.andExpect(jsonPath("$[0].latitude").value(42.5))
				.andExpect(jsonPath("$[0].longitude").value(23.25));
	}

	@Test
	void sectorsListsAllSixteen() throws Exception {
		call("/api/sectors")
				.andExpect(jsonPath("$", hasSize(16)))
				.andExpect(jsonPath("$[1].code").value("SOFTWARE_DATA"))
				.andExpect(jsonPath("$[1].name").value("Software & Data"));
	}

	@Test
	void countriesListsOnlyThoseWithVisibleCompanies() throws Exception {
		call("/api/countries").andExpect(jsonPath("$[*].name", contains("Bulgaria", "France", "Germany")));
	}

	private ResultActions call(String url) throws Exception {
		return mvc.perform(get(url)).andExpect(status().isOk());
	}

	private static ResultMatcher names(String... names) {
		return jsonPath("$.items[*].name", contains(names));
	}

	private UUID insertCity(String name, String country) {
		return jdbc.queryForObject("""
				INSERT INTO cities (wikidata_id, name, country_code, latitude, longitude)
				VALUES (?, ?, ?, 42.5, 23.25) RETURNING id""", UUID.class, name, name, country);
	}

	private UUID insertCompany(String name, Integer foundedYear, String country, UUID city, String... sectors) {
		UUID id = jdbc.queryForObject("""
				INSERT INTO companies (wikidata_id, domain, name, website_url, founded_year, country_code, city_id)
				VALUES (?, 'example.com', ?, 'https://example.com', ?, ?, ?) RETURNING id""", UUID.class, name, name,
				foundedYear, country, city);
		for (String sector : sectors) {
			jdbc.update("INSERT INTO company_sectors (company_id, sector) VALUES (?, ?)", id, sector);
		}
		return id;
	}

}
