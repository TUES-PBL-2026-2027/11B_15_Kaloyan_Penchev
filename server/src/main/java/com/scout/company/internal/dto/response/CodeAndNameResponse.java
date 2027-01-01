package com.scout.company.internal.dto.response;

import com.scout.company.api.Country;
import com.scout.company.api.Sector;

public record CodeAndNameResponse(String code, String name) {

	public static CodeAndNameResponse of(Sector sector) {
		return new CodeAndNameResponse(sector.name(), sector.displayName());
	}

	public static CodeAndNameResponse of(Country country) {
		return new CodeAndNameResponse(country.name(), country.displayName());
	}

}
