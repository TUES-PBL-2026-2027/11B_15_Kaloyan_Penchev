package com.scout.ingestion.internal.service;

import com.scout.company.api.CompanyApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnBooleanProperty("scout.ingestion.enabled")
class ImportSchedule {

	private final ImportService importService;

	private final CompanyApi companyApi;

	ImportSchedule(ImportService importService, CompanyApi companyApi) {
		this.importService = importService;
		this.companyApi = companyApi;
	}

	@EventListener(ApplicationReadyEvent.class)
	void importIfEmpty() {
		if (!companyApi.hasCompanies()) {
			importService.importCompanies();
		}
	}

	@Scheduled(cron = "0 0 3 * * MON", zone = "Europe/Sofia")
	void importEveryWeek() {
		importService.importCompanies();
	}

}
