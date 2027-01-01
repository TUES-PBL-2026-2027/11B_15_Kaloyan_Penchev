package com.scout.ingestion.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Year;

import com.scout.company.api.Country;
import com.scout.company.api.ImportedCity;
import com.scout.company.api.ImportedCompany;
import com.scout.company.api.Sector;
import com.scout.ingestion.internal.wikidata.WikidataCity;
import com.scout.ingestion.internal.wikidata.WikidataCompany;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ImportMapperTests {

	@Test
	void mapsACompany() {
		ImportedCompany company = ImportMapper.toCompany(company("Lumipay", "Payments", "https://www.Lumipay.com/en",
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
		assertThat(ImportMapper.toCompany(company("Lumipay", null, website, "2020", "business", null))).isEmpty();
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = 161)
	void skipsCompaniesWithoutAUsableName(Integer length) {
		String name = length == null ? null : "a".repeat(length);

		assertThat(ImportMapper.toCompany(company(name, null, "https://a.com", "2020", "business", null))).isEmpty();
	}

	@Test
	void skipsCompaniesFoundedTooEarlyOrInTheFuture() {
		int nextYear = Year.now().getValue() + 1;

		assertThat(ImportMapper.toCompany(foundedIn(2014))).isEmpty();
		assertThat(ImportMapper.toCompany(foundedIn(2015))).isPresent();
		assertThat(ImportMapper.toCompany(foundedIn(nextYear))).isEmpty();
	}

	@Test
	void skipsSchoolsAndSimilarTypes() {
		assertThat(ImportMapper.toCompany(company("A", null, "https://a.com", "2020", "business|private school", null)))
				.isEmpty();
	}

	@Test
	void shortensLongDescriptions() {
		ImportedCompany company = ImportMapper.toCompany(company("A", "a".repeat(301), "https://a.com", "2020", null,
				null)).orElseThrow();

		assertThat(company.shortDescription()).hasSize(300).endsWith("…");
	}

	@Test
	void aCountryIsNotACity() {
		ImportedCompany company = ImportMapper.toCompany(company("A", null, "https://a.com", "2020", null, "Q183"))
				.orElseThrow();

		assertThat(company.cityWikidataId()).isNull();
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

	private static WikidataCompany foundedIn(int year) {
		return company("A", null, "https://a.com", String.valueOf(year), "business", null);
	}

	private static WikidataCompany company(String name, String description, String website, String foundedYear,
			String types, String cityId) {
		return new WikidataCompany("Q1", name, description, website, "http://commons.wikimedia.org/logo.png",
				"lumi pay", foundedYear, "DE", cityId, types, null);
	}

}
