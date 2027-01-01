package com.scout.ingestion.internal.service;

import static com.scout.company.api.Sector.AI;
import static com.scout.company.api.Sector.EDUCATION;
import static com.scout.company.api.Sector.FINTECH;
import static com.scout.company.api.Sector.FOOD_AGRICULTURE;
import static com.scout.company.api.Sector.OTHER;
import static com.scout.company.api.Sector.SOFTWARE_DATA;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SectorClassifierTests {

	@Test
	void aCompanyCanHaveSeveralSectors() {
		assertThat(SectorClassifier.classify("Software industry|educational technology", null))
				.containsExactlyInAnyOrder(SOFTWARE_DATA, EDUCATION);
	}

	@Test
	void descriptionIsIgnoredWhenTheIndustryMatches() {
		assertThat(SectorClassifier.classify("bank", "German coffee company")).containsExactly(FINTECH);
	}

	@Test
	void descriptionIsUsedWhenTheIndustryDoesNotMatch() {
		assertThat(SectorClassifier.classify(null, "German coffee company")).containsExactly(FOOD_AGRICULTURE);
		assertThat(SectorClassifier.classify("franchising", "German coffee company"))
				.containsExactly(FOOD_AGRICULTURE);
	}

	@Test
	void companiesWithoutAMatchAreOther() {
		assertThat(SectorClassifier.classify(null, null)).containsExactly(OTHER);
		assertThat(SectorClassifier.classify(null, "company in London, United Kingdom")).containsExactly(OTHER);
	}

	@Test
	void wordsMatchOnlyFromTheirStart() {
		assertThat(SectorClassifier.classify(null, "AI lab")).containsExactly(AI);
		assertThat(SectorClassifier.classify(null, "company that makes it easy to send mail")).containsExactly(OTHER);
	}

}
