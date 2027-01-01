package com.scout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import com.scout.company.api.CompanyImportApi;
import com.scout.company.api.Country;
import com.scout.company.api.ImportedCompany;
import com.scout.company.api.Sector;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = "scout.notification.enabled=true")
class WeeklyDigestTests {

	@MockitoBean
	private JavaMailSender mailSender;

	@Autowired
	private CompanyImportApi companyImport;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void prepareMail() {
		given(mailSender.createMimeMessage()).willAnswer(call -> new MimeMessage((Session) null));
	}

	@AfterEach
	void deleteData() {
		jdbc.update("DELETE FROM email_notifications");
		jdbc.update("DELETE FROM users");
		jdbc.update("DELETE FROM companies");
	}

	@Test
	void anImportEmailsOnlyVerifiedUsersWhoTurnedTheDigestOn() throws Exception {
		importCompanies("Followed");
		insertFollower("on@example.com", true, true);
		insertFollower("off@example.com", true, false);
		insertFollower("unverified@example.com", false, true);

		importCompanies("Followed", "New");

		ArgumentCaptor<MimeMessage> message = ArgumentCaptor.captor();
		verify(mailSender, timeout(5000)).send(message.capture());
		verify(mailSender, after(300).times(1)).send(any(MimeMessage.class));
		assertThat(message.getValue().getRecipients(Message.RecipientType.TO)[0]).hasToString("on@example.com");
		assertThat(message.getValue().getSubject()).isEqualTo("New on Scout this week");
		assertThat(jdbc.queryForList("SELECT type FROM email_notifications", String.class))
				.containsExactly("WEEKLY_DIGEST");
	}

	@Test
	void anImportWithoutNewCompaniesSendsNothing() {
		importCompanies("Followed");
		insertFollower("on@example.com", true, true);

		importCompanies("Followed");

		verify(mailSender, after(300).never()).send(any(MimeMessage.class));
	}

	private void importCompanies(String... names) {
		companyImport.importCompanies(List.of(), Stream.of(names).map(WeeklyDigestTests::company).toList());
	}

	private void insertFollower(String email, boolean verified, boolean digestEnabled) {
		UUID user = jdbc.queryForObject("""
				INSERT INTO users (email, password_hash, email_verified_at)
				VALUES (?, 'hash', CASE WHEN ? THEN now() END) RETURNING id""", UUID.class, email, verified);
		jdbc.update("INSERT INTO user_profiles (user_id, first_name, last_name, digest_enabled) VALUES (?, 'A', 'B', ?)",
				user, digestEnabled);
		jdbc.update("INSERT INTO company_follows (user_id, company_id) SELECT ?, id FROM companies", user);
	}

	private static ImportedCompany company(String name) {
		return new ImportedCompany(name, "example.com", name, null, "https://example.com", null, null, (short) 2020,
				Country.DE, null, Set.of(Sector.FINTECH));
	}

}
