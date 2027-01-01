package com.scout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Checks the rules that the database itself guarantees. Every test is rolled back. */
@SpringBootTest
@Transactional
class DatabaseSchemaTests {

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void migrationsCreateAllTables() {
		var tables = jdbc.queryForList(
				"SELECT table_name FROM information_schema.tables WHERE table_schema = current_schema()", String.class);

		assertThat(tables).containsExactlyInAnyOrder("flyway_schema_history",
				"users", "user_profiles", "auth_tokens", "refresh_sessions",
				"cities", "companies", "company_sectors",
				"user_interests", "company_follows",
				"ai_conversations", "ai_messages",
				"email_notifications");
	}

	@Test
	void rejectsTwoUsersWithTheSameEmail() {
		insertUser("schema-test@example.invalid");

		assertThatThrownBy(() -> insertUser("schema-test@example.invalid")).isInstanceOf(DuplicateKeyException.class);
	}

	@Test
	void rejectsCompanyWithoutName() {
		assertThatThrownBy(() -> insertCompany(null, null)).isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("\"name\"");
	}

	@Test
	void rejectsImportingTheSameCompanyTwice() {
		insertCompany("Acme", null);

		assertThatThrownBy(() -> insertCompany("Acme again", null)).isInstanceOf(DuplicateKeyException.class)
				.hasMessageContaining("wikidata_id");
	}

	@Test
	void rejectsTheSameSectorTwiceForOneCompany() {
		UUID company = insertCompany("Acme", null);
		insertSector(company, "FINTECH");
		insertSector(company, "AI");

		assertThatThrownBy(() -> insertSector(company, "AI")).isInstanceOf(DuplicateKeyException.class);
	}

	@Test
	void rejectsFollowingACompanyThatDoesNotExist() {
		UUID user = insertUser("schema-test@example.invalid");

		assertThatThrownBy(() -> follow(user, UUID.randomUUID())).isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("foreign key");
	}

	@Test
	void rejectsTwoEmailsWithTheSameDedupKey() {
		insertEmail(null, "schema-test-digest");

		assertThatThrownBy(() -> insertEmail(null, "schema-test-digest")).isInstanceOf(DuplicateKeyException.class);
	}

	@Test
	void deletingAUserDeletesTheirDataButKeepsTheEmailRecord() {
		UUID user = insertUser("schema-test@example.invalid");
		UUID company = insertCompany("Acme", null);
		jdbc.update("INSERT INTO user_profiles (user_id, first_name, last_name) VALUES (?, 'Ana', 'Ivanova')", user);
		jdbc.update("INSERT INTO auth_tokens (user_id, purpose, token_digest, expires_at) VALUES (?, 'X', 'x', now())", user);
		jdbc.update("INSERT INTO refresh_sessions (user_id, token_hash, expires_at) VALUES (?, 'x', now())", user);
		jdbc.update("INSERT INTO user_interests (user_id, type, value) VALUES (?, 'COUNTRY', 'BG')", user);
		follow(user, company);
		UUID conversation = jdbc.queryForObject(
				"INSERT INTO ai_conversations (user_id, title) VALUES (?, 'Chat') RETURNING id", UUID.class, user);
		jdbc.update("INSERT INTO ai_messages (conversation_id, role, content) VALUES (?, 'USER', 'Hi')", conversation);
		UUID email = insertEmail(user, "schema-test-verification");

		jdbc.update("DELETE FROM users WHERE id = ?", user);

		for (String table : new String[] { "user_profiles", "auth_tokens", "refresh_sessions", "user_interests",
				"company_follows", "ai_conversations" }) {
			assertThat(count(table, "user_id", user)).as(table).isZero();
		}
		assertThat(count("ai_messages", "conversation_id", conversation)).isZero();
		assertThat(count("companies", "id", company)).isOne();
		assertThat(jdbc.queryForObject("SELECT recipient_user_id FROM email_notifications WHERE id = ?", UUID.class, email))
				.isNull();
	}

	@Test
	void deletingACityKeepsItsCompanies() {
		UUID city = jdbc.queryForObject("""
				INSERT INTO cities (wikidata_id, name, country_code, latitude, longitude)
				VALUES ('test-city', 'Sofia', 'BG', 42.697700, 23.321900) RETURNING id""", UUID.class);
		UUID company = insertCompany("Acme", city);

		jdbc.update("DELETE FROM cities WHERE id = ?", city);

		assertThat(jdbc.queryForObject("SELECT city_id FROM companies WHERE id = ?", UUID.class, company)).isNull();
	}

	private UUID insertUser(String email) {
		return jdbc.queryForObject("INSERT INTO users (email, password_hash) VALUES (?, 'hash') RETURNING id",
				UUID.class, email);
	}

	private UUID insertCompany(String name, UUID city) {
		return jdbc.queryForObject("""
				INSERT INTO companies (wikidata_id, domain, name, website_url, country_code, city_id)
				VALUES ('test-company', 'example.com', ?, 'https://example.com', 'BG', ?) RETURNING id""",
				UUID.class, name, city);
	}

	private void insertSector(UUID company, String sector) {
		jdbc.update("INSERT INTO company_sectors (company_id, sector) VALUES (?, ?)", company, sector);
	}

	private void follow(UUID user, UUID company) {
		jdbc.update("INSERT INTO company_follows (user_id, company_id) VALUES (?, ?)", user, company);
	}

	private UUID insertEmail(UUID user, String dedupKey) {
		return jdbc.queryForObject("""
				INSERT INTO email_notifications (recipient_user_id, recipient_email, type, dedup_key, scheduled_at)
				VALUES (?, 'schema-test@example.invalid', 'X', ?, now()) RETURNING id""", UUID.class, user, dedupKey);
	}

	private int count(String table, String column, UUID id) {
		return jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE " + column + " = ?", Integer.class, id);
	}

}
