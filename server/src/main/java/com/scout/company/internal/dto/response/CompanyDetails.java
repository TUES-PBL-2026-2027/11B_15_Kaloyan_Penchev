package com.scout.company.internal.dto.response;

import java.util.List;
import java.util.UUID;

import com.scout.company.internal.entity.Company;

/** Everything the company page shows. */
public record CompanyDetails(UUID id, String name, String shortDescription, String logoUrl, Short foundedYear,
		CodeAndName country, CityReference city, List<CodeAndName> sectors, String websiteUrl, String linkedinUrl) {

	public static CompanyDetails of(Company company) {
		return new CompanyDetails(company.getId(), company.getName(), company.getShortDescription(),
				company.getLogoUrl(), company.getFoundedYear(), CodeAndName.of(company.getCountry()),
				CityReference.ofNullable(company.getCity()),
				company.getSectors().stream().sorted().map(CodeAndName::of).toList(), company.getWebsiteUrl(),
				company.getLinkedinUrl());
	}

}
