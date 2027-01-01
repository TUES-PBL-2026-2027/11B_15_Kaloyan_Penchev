package com.scout.ingestion.internal.service;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.scout.company.api.CompanyImportApi;
import org.junit.jupiter.api.Test;

class ImportScheduleTests {

	private final ImportService importService = mock();

	private final CompanyImportApi companyImport = mock();

	private final ImportSchedule schedule = new ImportSchedule(importService, companyImport);

	@Test
	void importsAtStartupWhenThereAreNoCompanies() {
		given(companyImport.hasCompanies()).willReturn(false);

		schedule.importIfEmpty();

		verify(importService).importCompanies();
	}

	@Test
	void doesNotImportAtStartupWhenThereAreCompanies() {
		given(companyImport.hasCompanies()).willReturn(true);

		schedule.importIfEmpty();

		verify(importService, never()).importCompanies();
	}

}
