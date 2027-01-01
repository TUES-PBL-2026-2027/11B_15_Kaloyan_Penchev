package com.scout.company.internal.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.scout.company.api.CompanyImportApi;
import com.scout.company.api.ImportResult;
import com.scout.company.api.ImportedCity;
import com.scout.company.api.ImportedCompany;
import com.scout.company.event.CompaniesAdded;
import com.scout.company.internal.entity.City;
import com.scout.company.internal.entity.Company;
import com.scout.company.internal.repository.CityRepository;
import com.scout.company.internal.repository.CompanyRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CompanyImportService implements CompanyImportApi {

	private final CompanyRepository companies;

	private final CityRepository cities;

	private final ApplicationEventPublisher events;

	CompanyImportService(CompanyRepository companies, CityRepository cities, ApplicationEventPublisher events) {
		this.companies = companies;
		this.cities = cities;
		this.events = events;
	}

	@Override
	@Transactional(readOnly = true)
	public boolean hasCompanies() {
		return companies.count() > 0;
	}

	@Override
	@Transactional
	public ImportResult importCompanies(List<ImportedCity> importedCities, List<ImportedCompany> importedCompanies) {
		Map<String, City> citiesByWikidataId = saveCities(importedCities);
		Map<String, Company> existing = companies.findAll().stream()
				.collect(Collectors.toMap(Company::getWikidataId, Function.identity()));
		List<UUID> addedIds = new ArrayList<>();
		int refreshed = 0;
		int locked = 0;
		for (ImportedCompany imported : importedCompanies) {
			City city = citiesByWikidataId.get(imported.cityWikidataId());
			Company company = existing.get(imported.wikidataId());
			if (company == null) {
				addedIds.add(companies.save(new Company(imported, city)).getId());
			}
			else if (company.isLocked()) {
				locked++;
			}
			else {
				company.update(imported, city);
				refreshed++;
			}
		}
		boolean firstImport = existing.isEmpty();
		if (!firstImport && !addedIds.isEmpty()) {
			events.publishEvent(new CompaniesAdded(addedIds));
		}
		return new ImportResult(addedIds.size(), refreshed, locked);
	}

	private Map<String, City> saveCities(List<ImportedCity> importedCities) {
		Map<String, City> citiesByWikidataId = cities.findAll().stream()
				.collect(Collectors.toMap(City::getWikidataId, Function.identity()));
		for (ImportedCity imported : importedCities) {
			City city = citiesByWikidataId.get(imported.wikidataId());
			if (city == null) {
				citiesByWikidataId.put(imported.wikidataId(), cities.save(new City(imported)));
			}
			else {
				city.update(imported);
			}
		}
		return citiesByWikidataId;
	}

}
