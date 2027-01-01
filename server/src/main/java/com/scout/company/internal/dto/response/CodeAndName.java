package com.scout.company.internal.dto.response;

import com.scout.company.api.Country;
import com.scout.company.api.Sector;

public record CodeAndName(String code, String name) {

	public static CodeAndName of(Sector sector) {
		return new CodeAndName(sector.name(), sector.displayName());
	}

	public static CodeAndName of(Country country) {
		return new CodeAndName(country.name(), country.displayName());
	}

}
