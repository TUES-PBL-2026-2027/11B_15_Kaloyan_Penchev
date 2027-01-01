package com.scout.company.api;

import java.math.BigDecimal;

public record ImportedCity(String wikidataId, String name, Country country, BigDecimal latitude, BigDecimal longitude) {
}
