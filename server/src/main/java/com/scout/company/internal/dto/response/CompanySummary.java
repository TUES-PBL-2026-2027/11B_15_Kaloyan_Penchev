package com.scout.company.internal.dto.response;

import java.util.List;
import java.util.UUID;

import com.scout.company.internal.entity.Company;

/** What the feed shows for each company. */
public record CompanySummary(UUID id, String name, String shortDescription, String logoUrl, Short foundedYear,
		CodeAndName country, CityReference city, List<CodeAndName> sectors) {

	public static CompanySummary of(Company company) {
		return new CompanySummary(company.getId(), company.getName(), company.getShortDescription(),
				company.getLogoUrl(), company.getFoundedYear(), CodeAndName.of(company.getCountry()),
				CityReference.ofNullable(company.getCity()),
				company.getSectors().stream().sorted().map(CodeAndName::of).toList());
	}

}
