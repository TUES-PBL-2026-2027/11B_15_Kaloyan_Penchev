package com.scout.company.internal.dto.response;

import java.util.List;
import java.util.UUID;

import com.scout.company.internal.entity.Company;

public record CompanySummaryResponse(UUID id, String name, String shortDescription, String logoUrl, Short foundedYear,
		CodeAndNameResponse country, CityReferenceResponse city, List<CodeAndNameResponse> sectors) {

	public static CompanySummaryResponse of(Company company) {
		return new CompanySummaryResponse(company.getId(), company.getName(), company.getShortDescription(),
				company.getLogoUrl(), company.getFoundedYear(), CodeAndNameResponse.of(company.getCountry()),
				CityReferenceResponse.ofNullable(company.getCity()),
				company.getSectors().stream().sorted().map(CodeAndNameResponse::of).toList());
	}

}
