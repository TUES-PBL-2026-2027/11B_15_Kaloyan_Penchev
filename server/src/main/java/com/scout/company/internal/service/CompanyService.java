package com.scout.company.internal.service;

import static com.scout.company.internal.repository.CompanyFilters.inAnyCountry;
import static com.scout.company.internal.repository.CompanyFilters.inAnySector;
import static com.scout.company.internal.repository.CompanyFilters.inCity;
import static com.scout.company.internal.repository.CompanyFilters.nameContains;
import static com.scout.company.internal.repository.CompanyFilters.visible;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.scout.company.api.Country;
import com.scout.company.api.Sector;
import com.scout.company.internal.dto.response.CityOnGlobe;
import com.scout.company.internal.dto.response.CodeAndName;
import com.scout.company.internal.dto.response.CompanyDetails;
import com.scout.company.internal.dto.response.CompanySummary;
import com.scout.company.internal.dto.response.PageResponse;
import com.scout.company.internal.entity.Company;
import com.scout.company.internal.repository.CompanyRepository;
import com.scout.shared.NotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Order;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CompanyService {

	/** The id comes last, so companies with the same year and name keep their order between pages. */
	private static final Sort NEWEST_FIRST = Sort.by(Order.desc("foundedYear").nullsLast(), Order.asc("name"),
			Order.asc("id"));

	private final CompanyRepository companies;

	CompanyService(CompanyRepository companies) {
		this.companies = companies;
	}

	/** Filters that are null or empty are ignored. */
	public PageResponse<CompanySummary> findCompanies(String search, List<Sector> sectors, List<Country> countries,
			UUID cityId, int page, int size) {
		Specification<Company> filter = visible();
		if (search != null && !search.isBlank()) {
			filter = filter.and(nameContains(search.strip()));
		}
		if (sectors != null && !sectors.isEmpty()) {
			filter = filter.and(inAnySector(sectors));
		}
		if (countries != null && !countries.isEmpty()) {
			filter = filter.and(inAnyCountry(countries));
		}
		if (cityId != null) {
			filter = filter.and(inCity(cityId));
		}
		return PageResponse.of(companies.findAll(filter, PageRequest.of(page, size, NEWEST_FIRST))
				.map(CompanySummary::of));
	}

	public CompanyDetails getCompany(UUID id) {
		return companies.findByIdAndHiddenFalse(id)
				.map(CompanyDetails::of)
				.orElseThrow(() -> new NotFoundException("Company not found"));
	}

	public List<CityOnGlobe> getCities() {
		return companies.findCitiesWithCompanies();
	}

	public List<CodeAndName> getSectors() {
		return Arrays.stream(Sector.values()).map(CodeAndName::of).toList();
	}

	public List<CodeAndName> getCountries() {
		return companies.findCountriesWithCompanies().stream().sorted().map(CodeAndName::of).toList();
	}

}
