package com.scout.personalization.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PersonalizationControllerTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID maria;

	private UUID ivan;

	@BeforeEach
	void createUsers() {
		maria = insertUser("maria@example.com");
		ivan = insertUser("ivan@example.com");
	}

	@Test
	void everythingNeedsSigningIn() throws Exception {
		String company = "/api/follows/" + UUID.randomUUID();
		mvc.perform(get("/api/follows")).andExpect(status().isUnauthorized());
		mvc.perform(put(company)).andExpect(status().isUnauthorized());
		mvc.perform(delete(company)).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/recommendations")).andExpect(status().isUnauthorized());
	}

	@Test
	void followingAndUnfollowingChangesOnlyMyList() throws Exception {
		UUID company = insertCompany("AlphaPay", 2020, "DE", "FINTECH");

		call(maria, put("/api/follows/" + company)).andExpect(status().isNoContent());

		call(maria, get("/api/follows")).andExpect(names("AlphaPay"))
				.andExpect(jsonPath("$[0].country.name").value("Germany"))
				.andExpect(jsonPath("$[0].sectors[0].code").value("FINTECH"));
		call(ivan, get("/api/follows")).andExpect(jsonPath("$", hasSize(0)));
		call(ivan, delete("/api/follows/" + company)).andExpect(status().isNoContent());
		call(maria, get("/api/follows")).andExpect(names("AlphaPay"));

		call(maria, delete("/api/follows/" + company)).andExpect(status().isNoContent());
		call(maria, get("/api/follows")).andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void followingTwiceKeepsTheFirstFollow() throws Exception {
		UUID company = insertCompany("AlphaPay", 2020, "DE", "FINTECH");
		insertFollow(maria, company, 5);

		call(maria, put("/api/follows/" + company)).andExpect(status().isNoContent());

		assertThat(jdbc.queryForObject("SELECT followed_at < now() - interval '4 days' FROM company_follows",
				Boolean.class)).isTrue();
	}

	@Test
	void newestFollowsComeFirst() throws Exception {
		insertFollow(maria, insertCompany("Older", 2024, "DE", "AI"), 2);
		insertFollow(maria, insertCompany("Newest", 2015, "DE", "AI"), 0);
		insertFollow(maria, insertCompany("Oldest", 2025, "DE", "AI"), 3);

		call(maria, get("/api/follows")).andExpect(names("Newest", "Older", "Oldest"));
	}

	@Test
	void unknownAndHiddenCompaniesCannotBeFollowed() throws Exception {
		UUID hidden = insertCompany("Hidden", 2020, "DE", "AI");
		setHidden(hidden, true);

		for (UUID id : new UUID[] { hidden, UUID.randomUUID() }) {
			call(maria, put("/api/follows/" + id)).andExpect(status().isNotFound())
					.andExpect(jsonPath("$.detail").value("Company not found"));
		}
	}

	@Test
	void aHiddenCompanyReturnsToTheListWhenShownAgain() throws Exception {
		UUID company = insertCompany("AlphaPay", 2020, "DE", "FINTECH");
		insertFollow(maria, company, 1);

		setHidden(company, true);
		call(maria, get("/api/follows")).andExpect(jsonPath("$", hasSize(0)));
		call(maria, get("/api/recommendations")).andExpect(jsonPath("$", hasSize(0)));

		setHidden(company, false);
		call(maria, get("/api/follows")).andExpect(names("AlphaPay"));
	}

	@Test
	void aDeletedAccountCannotFollow() throws Exception {
		UUID company = insertCompany("AlphaPay", 2020, "DE", "FINTECH");

		call(UUID.randomUUID(), put("/api/follows/" + company)).andExpect(status().isUnauthorized());
	}

	@Test
	void recommendsTheMostSimilarCompaniesFirst() throws Exception {
		insertFollow(maria, insertCompany("Followed 1", 2020, "DE", "FINTECH"), 1);
		insertFollow(maria, insertCompany("Followed 2", 2020, "DE", "FINTECH"), 2);
		insertFollow(maria, insertCompany("Followed 3", 2020, "FR", "FINTECH"), 3);
		insertFollow(maria, insertCompany("Followed 4", 2020, "DE", "AI"), 4);
		insertCompany("French AI", 2026, "FR", "AI");
		insertCompany("Polish fintech", 2026, "PL", "FINTECH");
		insertCompany("German fintech", 2015, "DE", "FINTECH");
		insertCompany("French fintech", 2026, "FR", "FINTECH");
		insertCompany("Polish education", 2026, "PL", "EDUCATION");
		setHidden(insertCompany("Hidden fintech", 2026, "DE", "FINTECH"), true);

		call(maria, get("/api/recommendations"))
				.andExpect(names("German fintech", "French fintech", "Polish fintech", "French AI"));
		call(ivan, get("/api/recommendations")).andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void aSharedSectorCountsMoreThanASharedCountry() throws Exception {
		insertFollow(maria, insertCompany("Followed", 2020, "DE", "FINTECH"), 1);
		insertCompany("German retail", 2026, "DE", "COMMERCE_RETAIL");
		insertCompany("Polish fintech", 2015, "PL", "FINTECH");

		call(maria, get("/api/recommendations")).andExpect(names("Polish fintech", "German retail"));
	}

	@Test
	void equalMatchesAreSortedByNewestThenName() throws Exception {
		insertFollow(maria, insertCompany("Followed", 2020, "DE", "FINTECH"), 1);
		insertCompany("Unknown year", null, "PL", "FINTECH");
		insertCompany("Old", 2016, "PL", "FINTECH");
		insertCompany("New B", 2025, "PL", "FINTECH");
		insertCompany("New A", 2025, "PL", "FINTECH");

		call(maria, get("/api/recommendations")).andExpect(names("New A", "New B", "Old", "Unknown year"));
	}

	@Test
	void theSectorOtherDoesNotCount() throws Exception {
		insertFollow(maria, insertCompany("Followed", 2020, "DE", "OTHER"), 1);
		insertCompany("Polish other", 2026, "PL", "OTHER");
		insertCompany("German other", 2020, "DE", "OTHER");
		insertCompany("German retail", 2021, "DE", "COMMERCE_RETAIL");

		call(maria, get("/api/recommendations")).andExpect(names("German retail", "German other"));
	}

	@Test
	void recommendsAtMostTwenty() throws Exception {
		insertFollow(maria, insertCompany("Followed", 2020, "DE", "FINTECH"), 1);
		for (int i = 0; i < 25; i++) {
			insertCompany("Company " + i, 2020, "DE", "FINTECH");
		}

		call(maria, get("/api/recommendations")).andExpect(jsonPath("$", hasSize(20)));
	}

	private ResultActions call(UUID user, MockHttpServletRequestBuilder request) throws Exception {
		return mvc.perform(request.with(jwt().jwt(token -> token.subject(user.toString()))));
	}

	private static ResultMatcher names(String... names) {
		return jsonPath("$[*].name", contains(names));
	}

	private UUID insertUser(String email) {
		return jdbc.queryForObject("INSERT INTO users (email, password_hash) VALUES (?, 'hash') RETURNING id",
				UUID.class, email);
	}

	private UUID insertCompany(String name, Integer foundedYear, String country, String... sectors) {
		UUID id = jdbc.queryForObject("""
				INSERT INTO companies (wikidata_id, domain, name, website_url, founded_year, country_code)
				VALUES (?, 'example.com', ?, 'https://example.com', ?, ?) RETURNING id""", UUID.class, name, name,
				foundedYear, country);
		for (String sector : sectors) {
			jdbc.update("INSERT INTO company_sectors (company_id, sector) VALUES (?, ?)", id, sector);
		}
		return id;
	}

	private void insertFollow(UUID user, UUID company, int daysAgo) {
		jdbc.update("""
				INSERT INTO company_follows (user_id, company_id, followed_at)
				VALUES (?, ?, now() - ? * interval '1 day')""", user, company, daysAgo);
	}

	private void setHidden(UUID company, boolean hidden) {
		jdbc.update("UPDATE companies SET is_hidden = ? WHERE id = ?", hidden, company);
	}

}
