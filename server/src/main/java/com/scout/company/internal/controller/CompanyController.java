package com.scout.company.internal.controller;

import java.util.List;
import java.util.UUID;

import com.scout.company.api.Country;
import com.scout.company.api.Sector;
import com.scout.company.internal.dto.response.CityOnGlobeResponse;
import com.scout.company.internal.dto.response.CodeAndNameResponse;
import com.scout.company.internal.dto.response.CompanyDetailsResponse;
import com.scout.company.internal.dto.response.CompanySummaryResponse;
import com.scout.company.internal.dto.response.PageResponse;
import com.scout.company.internal.service.CompanyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@Tag(name = "Companies")
class CompanyController {

	private static final int MAX_PAGE = 100_000;

	private static final int MAX_SIZE = 100;

	private final CompanyService service;

	CompanyController(CompanyService service) {
		this.service = service;
	}

	@GetMapping("/companies")
	@Operation(summary = "Browse companies, newest first. All filters are optional")
	PageResponse<CompanySummaryResponse> findCompanies(@RequestParam(required = false) String search,
			@RequestParam(required = false) List<Sector> sector, @RequestParam(required = false) List<Country> country,
			@RequestParam(required = false) UUID cityId, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		requireBetween("page", page, 0, MAX_PAGE);
		requireBetween("size", size, 1, MAX_SIZE);
		if (search != null && search.indexOf('\0') >= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "search contains an invalid character");
		}
		return service.findCompanies(search, sector, country, cityId, page, size);
	}

	@GetMapping("/companies/{id}")
	@Operation(summary = "Get one company")
	CompanyDetailsResponse getCompany(@PathVariable UUID id) {
		return service.getCompany(id);
	}

	@GetMapping("/cities")
	@Operation(summary = "List the cities that have companies, for the globe")
	List<CityOnGlobeResponse> getCities() {
		return service.getCities();
	}

	@GetMapping("/sectors")
	@Operation(summary = "List all sectors")
	List<CodeAndNameResponse> getSectors() {
		return service.getSectors();
	}

	@GetMapping("/countries")
	@Operation(summary = "List the countries that have companies")
	List<CodeAndNameResponse> getCountries() {
		return service.getCountries();
	}

	private static void requireBetween(String name, int value, int min, int max) {
		if (value < min || value > max) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"%s must be between %d and %d".formatted(name, min, max));
		}
	}

}
