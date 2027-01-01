package com.scout.company.internal.dto.response;

import java.util.List;
import java.util.UUID;

import com.scout.company.api.CityReferenceResponse;
import com.scout.company.api.CodeAndNameResponse;

public record CompanyDetailsResponse(UUID id, String name, String shortDescription, String logoUrl, Short foundedYear,
		CodeAndNameResponse country, CityReferenceResponse city, List<CodeAndNameResponse> sectors, String websiteUrl,
		String linkedinUrl) {
}
