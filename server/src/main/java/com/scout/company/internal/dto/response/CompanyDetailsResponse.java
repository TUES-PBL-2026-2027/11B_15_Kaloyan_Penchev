package com.scout.company.internal.dto.response;

import java.util.List;
import java.util.UUID;

import com.scout.company.internal.entity.Company;

public record CompanyDetailsResponse(UUID id, String name, String shortDescription, String logoUrl, Short foundedYear,
		CodeAndNameResponse country, CityReferenceResponse city, List<CodeAndNameResponse> sectors, String websiteUrl, String linkedinUrl) {

	public static CompanyDetailsResponse of(Company company) {
		return new CompanyDetailsResponse(company.getId(), company.getName(), company.getShortDescription(),
				company.getLogoUrl(), company.getFoundedYear(), CodeAndNameResponse.of(company.getCountry()),
				CityReferenceResponse.ofNullable(company.getCity()),
				company.getSectors().stream().sorted().map(CodeAndNameResponse::of).toList(), company.getWebsiteUrl(),
				company.getLinkedinUrl());
	}

}
