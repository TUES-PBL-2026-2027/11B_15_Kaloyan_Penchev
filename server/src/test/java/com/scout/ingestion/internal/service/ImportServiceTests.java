package com.scout.ingestion.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Set;

import com.scout.company.api.CompanyImportApi;
import com.scout.company.api.ImportResult;
import com.scout.company.api.ImportedCity;
import com.scout.company.api.ImportedCompany;
import com.scout.ingestion.internal.wikidata.WikidataCity;
import com.scout.ingestion.internal.wikidata.WikidataClient;
import com.scout.ingestion.internal.wikidata.WikidataCompany;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ImportServiceTests {

	private static final WikidataCompany VALID = company("Q1", "https://a.com");

	private static final WikidataCompany INVALID = company("Q2", "not a website");

	private final WikidataClient wikidata = mock();

	private final CompanyImportApi companyImport = mock();

	@Test
	void savesValidCompaniesWithTheirCities() {
		given(wikidata.fetchCompanies()).willReturn(List.of(VALID, INVALID));
		given(wikidata.fetchCities(Set.of("Q64")))
				.willReturn(List.of(new WikidataCity("Q64", "Berlin", "DE", "POINT(13.4 52.5)")));
		given(companyImport.importCompanies(any(), any())).willReturn(new ImportResult(1, 0, 0));

		importWithMinimum(1);

		ArgumentCaptor<List<ImportedCity>> cities = ArgumentCaptor.captor();
		ArgumentCaptor<List<ImportedCompany>> companies = ArgumentCaptor.captor();
		verify(companyImport).importCompanies(cities.capture(), companies.capture());
		assertThat(cities.getValue()).extracting(ImportedCity::name).containsExactly("Berlin");
		assertThat(companies.getValue()).extracting(ImportedCompany::wikidataId).containsExactly("Q1");
	}

	@Test
	void savesNothingWhenThereAreTooFewCompanies() {
		given(wikidata.fetchCompanies()).willReturn(List.of(VALID, INVALID));
		given(wikidata.fetchCities(Set.of("Q64")))
				.willReturn(List.of(new WikidataCity("Q64", "Berlin", "DE", "POINT(13.4 52.5)")));

		importWithMinimum(2);

		verify(companyImport, never()).importCompanies(any(), any());
	}

	@Test
	void savesNothingWhenThereAreNoCities() {
		given(wikidata.fetchCompanies()).willReturn(List.of(VALID));
		given(wikidata.fetchCities(any())).willReturn(List.of());

		importWithMinimum(1);

		verify(companyImport, never()).importCompanies(any(), any());
	}

	@Test
	void aFailedDownloadSavesNothingAndDoesNotStopTheServer() {
		given(wikidata.fetchCompanies()).willThrow(new IllegalStateException("Wikidata is down"));

		importWithMinimum(1);

		verify(companyImport, never()).importCompanies(any(), any());
	}

	private void importWithMinimum(int minimumCompanies) {
		new ImportService(wikidata, companyImport, minimumCompanies).importCompanies();
	}

	private static WikidataCompany company(String id, String website) {
		return new WikidataCompany(id, "Name", null, website, null, null, "2020", List.of("DE"), List.of("Q64"), null,
				null);
	}

}
