package com.scout.company.internal.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

/** A pin on the globe. */
public record CityOnGlobe(UUID id, String name, BigDecimal latitude, BigDecimal longitude, long companyCount) {
}
