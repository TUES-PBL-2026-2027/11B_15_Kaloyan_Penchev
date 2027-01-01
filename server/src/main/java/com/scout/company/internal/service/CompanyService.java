package com.scout.company.internal.service;

import static com.scout.company.internal.repository.CompanyFilters.inAnyCountry;
import static com.scout.company.internal.repository.CompanyFilters.inAnySector;
import static com.scout.company.internal.repository.CompanyFilters.inCity;
import static com.scout.company.internal.repository.CompanyFilters.nameContains;
import static com.scout.company.internal.repository.CompanyFilters.visible;
import static com.scout.company.internal.repository.CompanyFilters.withIds;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.scout.company.api.CodeAndNameResponse;
import com.scout.company.api.CompanyApi;
import com.scout.company.api.CompanySummaryResponse;
import com.scout.company.api.Country;
import com.scout.company.api.Sector;
import com.scout.company.internal.dto.response.CityOnGlobeResponse;
import com.scout.company.internal.dto.response.CompanyDetailsResponse;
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
public class CompanyService implements CompanyApi {

	private static final Sort NEWEST_FIRST = Sort.by(Order.desc("foundedYear").nullsLast(), Order.asc("name"),
			Order.asc("id"));

	private final CompanyRepository companies;

	CompanyService(CompanyRepository companies) {
		this.companies = companies;
	}

	public PageResponse<CompanySummaryResponse> findCompanies(String search, List<Sector> sectors, List<Country> countries,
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
				.map(CompanyMapper::toSummary));
	}

	public CompanyDetailsResponse getCompany(UUID id) {
		return companies.findByIdAndHiddenFalse(id)
				.map(CompanyMapper::toDetails)
				.orElseThrow(() -> new NotFoundException("Company not found"));
	}

	@Override
	public boolean isVisible(UUID id) {
		return companies.existsByIdAndHiddenFalse(id);
	}

	@Override
	public List<CompanySummaryResponse> findVisible(Collection<UUID> ids) {
		return find(withIds(ids));
	}

	@Override
	public List<CompanySummaryResponse> findInAnySectorOrCountry(Collection<Sector> sectors,
			Collection<Country> countries) {
		return find(inAnySector(sectors).or(inAnyCountry(countries)));
	}

	public List<CityOnGlobeResponse> getCities() {
		return companies.findCitiesWithCompanies();
	}

	public List<CodeAndNameResponse> getSectors() {
		return Arrays.stream(Sector.values()).map(CodeAndNameResponse::of).toList();
	}

	public List<CodeAndNameResponse> getCountries() {
		return companies.findCountriesWithCompanies().stream().sorted().map(CodeAndNameResponse::of).toList();
	}

	private List<CompanySummaryResponse> find(Specification<Company> filter) {
		return companies.findAll(visible().and(filter)).stream().map(CompanyMapper::toSummary).toList();
	}

}
