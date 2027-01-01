package com.scout.company.internal.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record CityOnGlobeResponse(UUID id, String name, BigDecimal latitude, BigDecimal longitude, long companyCount) {
}
