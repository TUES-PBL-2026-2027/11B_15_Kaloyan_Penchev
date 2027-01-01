package com.scout.company.api;

import java.util.List;
import java.util.UUID;

public record CompanySummaryResponse(UUID id, String name, String shortDescription, String logoUrl, Short foundedYear,
		CodeAndNameResponse country, CityReferenceResponse city, List<CodeAndNameResponse> sectors) {
}
