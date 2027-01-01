package com.scout.ingestion.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.scout.company.api.Country;
import com.scout.company.api.ImportedCity;
import com.scout.company.api.ImportedCompany;
import com.scout.company.api.Sector;
import com.scout.ingestion.internal.wikidata.WikidataCity;
import com.scout.ingestion.internal.wikidata.WikidataCompany;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ImportMapperTests {

	@Test
	void mapsACompany() {
		ImportedCompany company = toCompany(company("Lumipay", "Payments", "https://www.Lumipay.com/en",
				"2020", "business", "Q64")).orElseThrow();

		assertThat(company.wikidataId()).isEqualTo("Q1");
		assertThat(company.domain()).isEqualTo("lumipay.com");
		assertThat(company.websiteUrl()).isEqualTo("https://www.Lumipay.com/en");
		assertThat(company.logoUrl()).isEqualTo("https://commons.wikimedia.org/logo.png");
		assertThat(company.linkedinUrl()).isEqualTo("https://www.linkedin.com/company/lumi%20pay");
		assertThat(company.foundedYear()).isEqualTo((short) 2020);
		assertThat(company.country()).isEqualTo(Country.DE);
		assertThat(company.cityWikidataId()).isEqualTo("Q64");
		assertThat(company.sectors()).containsExactly(Sector.FINTECH);
	}

	@ParameterizedTest
	@ValueSource(strings = { "ftp://example.com", "https:///example.com", "https://localhost", "example.com",
			"https://exa mple.com", "javascript:alert(1)" })
	void skipsCompaniesWithAnUnusableWebsite(String website) {
		assertThat(toCompany(company("Lumipay", null, website, "2020", "business", null))).isEmpty();
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = 161)
	void skipsCompaniesWithoutAUsableName(Integer length) {
		String name = length == null ? null : "a".repeat(length);

		assertThat(toCompany(company(name, null, "https://a.com", "2020", "business", null))).isEmpty();
	}

	@Test
	void skipsCompaniesFoundedTooEarlyOrInTheFuture() {
		int nextYear = Year.now().getValue() + 1;

		assertThat(toCompany(foundedIn(2014))).isEmpty();
		assertThat(toCompany(foundedIn(2015))).isPresent();
		assertThat(toCompany(foundedIn(nextYear))).isEmpty();
	}

	@Test
	void skipsSchoolsAndSimilarTypes() {
		assertThat(toCompany(company("A", null, "https://a.com", "2020", "business|private school", null)))
				.isEmpty();
	}

	@Test
	void shortensLongDescriptions() {
		ImportedCompany company = toCompany(company("A", "a".repeat(301), "https://a.com", "2020", null,
				null)).orElseThrow();

		assertThat(company.shortDescription()).hasSize(300).endsWith("…");
	}

	@Test
	void aCountryIsNotACity() {
		assertThat(ImportMapper.toCity(new WikidataCity("Q183", "Germany", "DE", "POINT(10 51)"))).isEmpty();
	}

	@Test
	void mapsACityWithItsPosition() {
		ImportedCity city = ImportMapper.toCity(new WikidataCity("Q84", "London", "GB", "POINT(-0.1275 51.5072222)"))
				.orElseThrow();

		assertThat(city.latitude()).isEqualByComparingTo("51.507222");
		assertThat(city.longitude()).isEqualByComparingTo("-0.1275");
		assertThat(city.country()).isEqualTo(Country.GB);
	}

	@Test
	void skipsCitiesWithoutANameOrPosition() {
		assertThat(ImportMapper.toCity(new WikidataCity("Q84", null, "GB", "POINT(1 2)"))).isEmpty();
		assertThat(ImportMapper.toCity(new WikidataCity("Q84", "London", "GB", "unknown"))).isEmpty();
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "unknown", "-2020", "20200" })
	void skipsCompaniesWithAnUnreadableYear(String year) {
		assertThat(toCompany(company("A", null, "https://a.com", year, "business", null))).isEmpty();
	}

	@Test
	void prefersTheCityAndCountryThatBelongTogether() {
		ImportedCompany company = toCompany(located(List.of("BE", "FR"), List.of("Q64", "Q90"))).orElseThrow();

		assertThat(company.cityWikidataId()).isEqualTo("Q90");
		assertThat(company.country()).isEqualTo(Country.FR);
	}

	@Test
	void usesTheFirstKnownCityAndCountryWhenNoneBelongTogether() {
		ImportedCompany company = toCompany(located(List.of("BE", "BG"), List.of("Q62", "Q64"))).orElseThrow();

		assertThat(company.cityWikidataId()).isEqualTo("Q64");
		assertThat(company.country()).isEqualTo(Country.BE);
	}

	@ParameterizedTest
	@CsvSource({ "lumi, lumi", "company/lumi, lumi", "https://fr.linkedin.com/company/lumi/about, lumi",
			"linkedin.com/company/lumi?x=1, lumi" })
	void readsLinkedinNamesAndAddresses(String value, String name) {
		assertThat(toCompany(linkedin(value)).orElseThrow().linkedinUrl())
				.isEqualTo("https://www.linkedin.com/company/" + name);
	}

	@Test
	void leavesOutLinkedinAddressesThatAreNotCompanies() {
		assertThat(toCompany(linkedin("https://www.linkedin.com/in/someone")).orElseThrow().linkedinUrl()).isNull();
	}

	private static Optional<ImportedCompany> toCompany(WikidataCompany company) {
		return ImportMapper.toCompany(company, Map.of("Q64", city("Q64", Country.DE), "Q90", city("Q90", Country.FR)));
	}

	private static ImportedCity city(String id, Country country) {
		return new ImportedCity(id, "City", country, BigDecimal.ONE, BigDecimal.ONE);
	}

	private static WikidataCompany located(List<String> countryCodes, List<String> cityIds) {
		return new WikidataCompany("Q1", "A", null, "https://a.com", null, null, "2020", countryCodes, cityIds, null,
				null);
	}

	private static WikidataCompany linkedin(String value) {
		return new WikidataCompany("Q1", "A", null, "https://a.com", null, value, "2020", List.of("DE"), List.of(),
				null, null);
	}

	private static WikidataCompany foundedIn(int year) {
		return company("A", null, "https://a.com", String.valueOf(year), "business", null);
	}

	private static WikidataCompany company(String name, String description, String website, String foundedYear,
			String types, String cityId) {
		return new WikidataCompany("Q1", name, description, website, "http://commons.wikimedia.org/logo.png",
				"lumi pay", foundedYear, List.of("DE"), cityId == null ? List.of() : List.of(cityId), types, null);
	}

}
