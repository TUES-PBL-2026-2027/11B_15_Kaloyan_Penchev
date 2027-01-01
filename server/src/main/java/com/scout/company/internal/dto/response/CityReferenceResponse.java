package com.scout.company.internal.dto.response;

import java.util.UUID;

import com.scout.company.internal.entity.City;

public record CityReferenceResponse(UUID id, String name) {

	static CityReferenceResponse ofNullable(City city) {
		return city == null ? null : new CityReferenceResponse(city.getId(), city.getName());
	}

}
