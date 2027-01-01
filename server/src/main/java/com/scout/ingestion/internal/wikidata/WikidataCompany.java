package com.scout.ingestion.internal.wikidata;

public record WikidataCompany(String id, String name, String description, String website, String logo, String linkedin,
		String foundedYear, String countryCode, String cityId, String types, String industries) {
}
