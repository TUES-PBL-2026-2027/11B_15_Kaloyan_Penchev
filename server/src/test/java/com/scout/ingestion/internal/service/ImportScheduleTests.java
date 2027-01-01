package com.scout.ingestion.internal.service;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.scout.company.api.CompanyApi;
import org.junit.jupiter.api.Test;

class ImportScheduleTests {

	private final ImportService importService = mock();

	private final CompanyApi companyApi = mock();

	private final ImportSchedule schedule = new ImportSchedule(importService, companyApi);

	@Test
	void importsAtStartupWhenThereAreNoCompanies() {
		given(companyApi.hasCompanies()).willReturn(false);

		schedule.importIfEmpty();

		verify(importService).importCompanies();
	}

	@Test
	void doesNotImportAtStartupWhenThereAreCompanies() {
		given(companyApi.hasCompanies()).willReturn(true);

		schedule.importIfEmpty();

		verify(importService, never()).importCompanies();
	}

}
