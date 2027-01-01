package com.scout.ingestion.internal.service;

import com.scout.company.api.CompanyImportApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBooleanProperty("scout.ingestion.enabled")
class ImportSchedule {

	private final ImportService importService;

	private final CompanyImportApi companyImport;

	ImportSchedule(ImportService importService, CompanyImportApi companyImport) {
		this.importService = importService;
		this.companyImport = companyImport;
	}

	@EventListener(ApplicationReadyEvent.class)
	void importIfEmpty() {
		if (!companyImport.hasCompanies()) {
			importService.importCompanies();
		}
	}

	@Scheduled(cron = "0 0 7 * * MON", zone = "Europe/Sofia")
	void importEveryWeek() {
		importService.importCompanies();
	}

}
