package com.scout.company.api;

import java.util.List;

public interface CompanyImportApi {

	boolean hasCompanies();

	ImportResult importCompanies(List<ImportedCity> cities, List<ImportedCompany> companies);

}
