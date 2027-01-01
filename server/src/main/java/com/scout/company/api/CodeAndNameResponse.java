package com.scout.company.api;

public record CodeAndNameResponse(String code, String name) {

	public static CodeAndNameResponse of(Sector sector) {
		return new CodeAndNameResponse(sector.name(), sector.displayName());
	}

	public static CodeAndNameResponse of(Country country) {
		return new CodeAndNameResponse(country.name(), country.displayName());
	}

}
