package com.scout.ingestion.internal.service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.scout.company.api.CompanyApi;
import com.scout.company.api.ImportResult;
import com.scout.company.api.ImportedCity;
import com.scout.company.api.ImportedCompany;
import com.scout.ingestion.internal.wikidata.WikidataClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
class ImportService {

	private static final Logger log = LoggerFactory.getLogger(ImportService.class);

	private final WikidataClient wikidata;

	private final CompanyApi companyApi;

	private final int minimumCompanies;

	ImportService(WikidataClient wikidata, CompanyApi companyApi,
			@Value("${scout.ingestion.minimum-companies}") int minimumCompanies) {
		this.wikidata = wikidata;
		this.companyApi = companyApi;
		this.minimumCompanies = minimumCompanies;
	}

	void importCompanies() {
		log.info("Company import started");
		try {
			List<ImportedCompany> companies = wikidata.fetchCompanies().stream()
					.map(ImportMapper::toCompany)
					.flatMap(Optional::stream)
					.toList();
			requireEnough(companies);
			ImportResult result = companyApi.importCompanies(fetchCities(companies), companies);
			log.info("Company import finished: {} added, {} refreshed, {} locked", result.added(), result.refreshed(),
					result.locked());
		}
		catch (RuntimeException exception) {
			log.error("Company import failed, nothing was saved", exception);
		}
	}

	private List<ImportedCity> fetchCities(List<ImportedCompany> companies) {
		Set<String> ids = companies.stream()
				.map(ImportedCompany::cityWikidataId)
				.filter(Objects::nonNull)
				.collect(Collectors.toSet());
		List<ImportedCity> cities = wikidata.fetchCities(ids).stream()
				.map(ImportMapper::toCity)
				.flatMap(Optional::stream)
				.toList();
		if (cities.isEmpty()) {
			throw new IllegalStateException("Wikidata returned no cities");
		}
		return cities;
	}

	private void requireEnough(List<ImportedCompany> companies) {
		if (companies.size() < minimumCompanies) {
			throw new IllegalStateException("Expected at least %d companies but found %d".formatted(minimumCompanies,
					companies.size()));
		}
	}

}
