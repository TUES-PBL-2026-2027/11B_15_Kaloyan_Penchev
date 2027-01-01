package com.scout.company.api;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CompanyApi {

	boolean isVisible(UUID id);

	List<CompanySummaryResponse> findVisible(Collection<UUID> ids);

	List<CompanySummaryResponse> findInAnySectorOrCountry(Collection<Sector> sectors, Collection<Country> countries);

}
