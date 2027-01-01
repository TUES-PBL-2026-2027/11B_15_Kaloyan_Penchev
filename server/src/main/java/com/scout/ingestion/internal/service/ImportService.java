package com.scout.ingestion.internal.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.scout.company.api.CompanyImportApi;
import com.scout.company.api.ImportResult;
import com.scout.company.api.ImportedCity;
import com.scout.company.api.ImportedCompany;
import com.scout.ingestion.internal.wikidata.WikidataClient;
import com.scout.ingestion.internal.wikidata.WikidataCompany;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
class ImportService {

	private static final Logger log = LoggerFactory.getLogger(ImportService.class);

	private final WikidataClient wikidata;

	private final CompanyImportApi companyImport;

	private final int minimumCompanies;

	ImportService(WikidataClient wikidata, CompanyImportApi companyImport,
			@Value("${scout.ingestion.minimum-companies}") int minimumCompanies) {
		this.wikidata = wikidata;
		this.companyImport = companyImport;
		this.minimumCompanies = minimumCompanies;
	}

	void importCompanies() {
		log.info("Company import started");
		try {
			List<WikidataCompany> found = wikidata.fetchCompanies();
			Map<String, ImportedCity> citiesById = fetchCities(found);
			List<ImportedCompany> companies = found.stream()
					.map(company -> ImportMapper.toCompany(company, citiesById))
					.flatMap(Optional::stream)
					.toList();
			requireEnough(companies);
			ImportResult result = companyImport.importCompanies(usedCities(companies, citiesById), companies);
			log.info("Company import finished: {} added, {} refreshed, {} locked", result.added(), result.refreshed(),
					result.locked());
		}
		catch (RuntimeException exception) {
			log.error("Company import failed, nothing was saved", exception);
		}
	}

	private Map<String, ImportedCity> fetchCities(List<WikidataCompany> companies) {
		Set<String> ids = companies.stream()
				.flatMap(company -> company.cityIds().stream())
				.collect(Collectors.toSet());
		Map<String, ImportedCity> citiesById = wikidata.fetchCities(ids).stream()
				.map(ImportMapper::toCity)
				.flatMap(Optional::stream)
				.collect(Collectors.toMap(ImportedCity::wikidataId, Function.identity()));
		if (citiesById.isEmpty()) {
			throw new IllegalStateException("Wikidata returned no cities");
		}
		return citiesById;
	}

	private static List<ImportedCity> usedCities(List<ImportedCompany> companies,
			Map<String, ImportedCity> citiesById) {
		return companies.stream()
				.map(ImportedCompany::cityWikidataId)
				.filter(Objects::nonNull)
				.distinct()
				.map(citiesById::get)
				.toList();
	}

	private void requireEnough(List<ImportedCompany> companies) {
		if (companies.size() < minimumCompanies) {
			throw new IllegalStateException("Expected at least %d companies but found %d".formatted(minimumCompanies,
					companies.size()));
		}
	}

}
