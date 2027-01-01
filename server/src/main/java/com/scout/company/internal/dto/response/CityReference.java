package com.scout.company.internal.dto.response;

import java.util.UUID;

import com.scout.company.internal.entity.City;

public record CityReference(UUID id, String name) {

	/** A company's city may be unknown. */
	static CityReference ofNullable(City city) {
		return city == null ? null : new CityReference(city.getId(), city.getName());
	}

}
