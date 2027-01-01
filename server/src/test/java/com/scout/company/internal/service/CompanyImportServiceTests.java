package com.scout.company.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.scout.company.api.CompanyImportApi;
import com.scout.company.api.Country;
import com.scout.company.api.ImportResult;
import com.scout.company.api.ImportedCity;
import com.scout.company.api.ImportedCompany;
import com.scout.company.api.Sector;
import com.scout.company.event.CompaniesAdded;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@RecordApplicationEvents
@Transactional
class CompanyImportServiceTests {

	private static final ImportedCity BERLIN = city("Q64", "Berlin");

	private static final ImportedCity MUNICH = city("Q1726", "Munich");

	@Autowired
	private CompanyImportApi companyImport;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ApplicationEvents events;

	@Test
	void addsNewCompanies() {
		assertThat(companyImport.hasCompanies()).isFalse();

		ImportResult result = importCompanies(company("Q1", "Lumipay", "Q64", Sector.FINTECH, Sector.AI),
				company("Q2", "Brightbot", null, Sector.OTHER));

		assertThat(result).isEqualTo(new ImportResult(2, 0, 0));
		assertThat(companyImport.hasCompanies()).isTrue();
		assertThat(read("Q1")).containsEntry("name", "Lumipay").containsEntry("city", "Berlin")
				.containsEntry("sectors", "AI,FINTECH").containsEntry("country_code", "DE");
		assertThat(read("Q2")).containsEntry("city", null);
	}

	@Test
	void announcesOnlyNewCompaniesAndNotTheFirstImport() {
		importCompanies(company("Q1", "Lumipay", "Q64", Sector.FINTECH));
		importCompanies(company("Q1", "Lumipay", "Q64", Sector.FINTECH));
		assertThat(events.stream(CompaniesAdded.class)).isEmpty();

		importCompanies(company("Q1", "Lumipay", "Q64", Sector.FINTECH), company("Q2", "Brightbot", null, Sector.AI));

		assertThat(events.stream(CompaniesAdded.class))
				.containsExactly(new CompaniesAdded(List.of((UUID) read("Q2").get("id"))));
	}

	@Test
	void updatesExistingCompaniesAndKeepsThemHidden() {
		importCompanies(company("Q1", "Lumipay", "Q64", Sector.FINTECH, Sector.AI));
		jdbc.update("UPDATE companies SET is_hidden = TRUE");
		Object id = read("Q1").get("id");

		ImportResult result = importCompanies(company("Q1", "Lumipay Group", "Q1726", Sector.FINTECH));

		assertThat(result).isEqualTo(new ImportResult(0, 1, 0));
		assertThat(read("Q1")).containsEntry("id", id).containsEntry("name", "Lumipay Group")
				.containsEntry("city", "Munich").containsEntry("sectors", "FINTECH").containsEntry("is_hidden", true);
	}

	@Test
	void doesNotChangeLockedCompanies() {
		importCompanies(company("Q1", "Lumipay", "Q64", Sector.FINTECH));
		jdbc.update("UPDATE companies SET is_locked = TRUE");

		ImportResult result = importCompanies(company("Q1", "Changed", null, Sector.OTHER));

		assertThat(result).isEqualTo(new ImportResult(0, 0, 1));
		assertThat(read("Q1")).containsEntry("name", "Lumipay").containsEntry("city", "Berlin")
				.containsEntry("sectors", "FINTECH");
	}

	@Test
	void doesNotUndoHidingAndLockingDuringTheImport() {
		importCompanies(company("Q1", "Lumipay", "Q64", Sector.FINTECH));
		entityManager.createQuery("from Company").getResultList();
		jdbc.update("UPDATE companies SET is_hidden = TRUE, is_locked = TRUE");

		importCompanies(company("Q1", "Lumipay Group", "Q64", Sector.FINTECH));

		assertThat(read("Q1")).containsEntry("is_hidden", true).containsEntry("is_locked", true);
	}

	@Test
	void keepsCompaniesThatAreNoLongerImported() {
		importCompanies(company("Q1", "Lumipay", "Q64", Sector.FINTECH));

		importCompanies(company("Q2", "Brightbot", null, Sector.AI));

		assertThat(read("Q1")).containsEntry("name", "Lumipay").containsEntry("city", "Berlin");
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void savesNothingWhenOneCompanyFails() {
		ImportedCompany tooLong = company("Q2", "a".repeat(161), null, Sector.AI);

		assertThatThrownBy(() -> companyImport.importCompanies(List.of(BERLIN),
				List.of(company("Q1", "Lumipay", "Q64", Sector.FINTECH), tooLong))).isInstanceOf(RuntimeException.class);

		assertThat(jdbc.queryForObject("SELECT count(*) FROM companies", Integer.class)).isZero();
		assertThat(jdbc.queryForObject("SELECT count(*) FROM cities", Integer.class)).isZero();
	}

	private ImportResult importCompanies(ImportedCompany... companies) {
		ImportResult result = companyImport.importCompanies(List.of(BERLIN, MUNICH), List.of(companies));
		entityManager.flush();
		entityManager.clear();
		return result;
	}

	private Map<String, Object> read(String wikidataId) {
		return jdbc.queryForMap("""
				SELECT c.*, city.name AS city,
					(SELECT string_agg(sector, ',' ORDER BY sector) FROM company_sectors WHERE company_id = c.id) AS sectors
				FROM companies c LEFT JOIN cities city ON city.id = c.city_id
				WHERE c.wikidata_id = ?""", wikidataId);
	}

	private static ImportedCity city(String id, String name) {
		return new ImportedCity(id, name, Country.DE, BigDecimal.ONE, BigDecimal.TWO);
	}

	private static ImportedCompany company(String id, String name, String cityId, Sector... sectors) {
		return new ImportedCompany(id, "example.com", name, null, "https://example.com", null, null, (short) 2020,
				Country.DE, cityId, Set.of(sectors));
	}

}
