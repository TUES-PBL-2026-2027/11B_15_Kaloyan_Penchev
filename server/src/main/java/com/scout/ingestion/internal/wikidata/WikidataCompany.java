package com.scout.ingestion.internal.wikidata;

import java.util.List;

public record WikidataCompany(String id, String name, String description, String website, String logo, String linkedin,
		String foundedYear, List<String> countryCodes, List<String> cityIds, String types,
		String industries) {
}
