package com.scout.company.internal.service;

import java.util.List;

import com.scout.company.api.CityReferenceResponse;
import com.scout.company.api.CodeAndNameResponse;
import com.scout.company.api.CompanySummaryResponse;
import com.scout.company.internal.dto.response.CompanyDetailsResponse;
import com.scout.company.internal.entity.City;
import com.scout.company.internal.entity.Company;

final class CompanyMapper {

	private CompanyMapper() {
	}

	static CompanySummaryResponse toSummary(Company company) {
		return new CompanySummaryResponse(company.getId(), company.getName(), company.getShortDescription(),
				company.getLogoUrl(), company.getFoundedYear(), CodeAndNameResponse.of(company.getCountry()),
				toReference(company.getCity()), sectorsOf(company));
	}

	static CompanyDetailsResponse toDetails(Company company) {
		return new CompanyDetailsResponse(company.getId(), company.getName(), company.getShortDescription(),
				company.getLogoUrl(), company.getFoundedYear(), CodeAndNameResponse.of(company.getCountry()),
				toReference(company.getCity()), sectorsOf(company), company.getWebsiteUrl(), company.getLinkedinUrl());
	}

	private static CityReferenceResponse toReference(City city) {
		return city == null ? null : new CityReferenceResponse(city.getId(), city.getName());
	}

	private static List<CodeAndNameResponse> sectorsOf(Company company) {
		return company.getSectors().stream().sorted().map(CodeAndNameResponse::of).toList();
	}

}
