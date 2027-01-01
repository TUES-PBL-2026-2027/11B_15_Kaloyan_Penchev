package com.scout.company.api;

import java.util.Set;

public record ImportedCompany(String wikidataId, String domain, String name, String shortDescription,
		String websiteUrl, String logoUrl, String linkedinUrl, short foundedYear, Country country,
		String cityWikidataId, Set<Sector> sectors) {
}
