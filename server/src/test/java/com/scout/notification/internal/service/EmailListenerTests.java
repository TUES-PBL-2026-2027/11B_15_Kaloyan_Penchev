package com.scout.notification.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import com.scout.auth.event.AccountDeleted;
import com.scout.auth.event.CodeCreated;
import com.scout.auth.event.CodePurpose;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "scout.notification.enabled=true")
class EmailListenerTests {

	private static final String ADDRESS = "ana@example.com";

	private static final Duration LIMIT = Duration.ofSeconds(5);

	@MockitoBean
	private JavaMailSender mailSender;

	@Autowired
	private ApplicationEventPublisher events;

	@Autowired
	private EmailListener listener;

	@Autowired
	private PlatformTransactionManager transactions;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID userId;

	@BeforeEach
	void createUser() {
		given(mailSender.createMimeMessage()).willAnswer(call -> new MimeMessage((Session) null));
		userId = jdbc.queryForObject("INSERT INTO users (email, password_hash) VALUES (?, 'hash') RETURNING id",
				UUID.class, ADDRESS);
	}

	@AfterEach
	void deleteData() {
		jdbc.update("DELETE FROM email_notifications");
		jdbc.update("DELETE FROM users");
	}

	@Test
	void sendsTheCodeAndRecordsItWithoutTheCode() throws Exception {
		publishInTransaction(codeCreated(CodePurpose.EMAIL_VERIFICATION));

		Map<String, Object> record = awaitStatus("SENT");
		MimeMessage message = sentMessage();
		assertThat(message.getRecipients(Message.RecipientType.TO)[0]).hasToString(ADDRESS);
		assertThat(message.getFrom()[0]).hasToString("Scout <no-reply@scout.example>");
		assertThat(message.getSubject()).isEqualTo("Confirm your email address");
		assertThat(bodyOf(message)).contains("text/plain", "text/html").containsSubsequence("482913", "482913");
		assertThat(record).containsEntry("recipient_email", ADDRESS).containsEntry("recipient_user_id", userId)
				.containsEntry("type", "EMAIL_VERIFICATION").containsEntry("attempt_count", 1);
		assertThat(record.get("sent_at")).isNotNull();
		assertThat(record.toString()).doesNotContain("482913");
	}

	@Test
	void passwordResetsHaveTheirOwnEmail() throws Exception {
		publishInTransaction(codeCreated(CodePurpose.PASSWORD_RESET));

		assertThat(awaitStatus("SENT")).containsEntry("type", "PASSWORD_RESET");
		assertThat(sentMessage().getSubject()).isEqualTo("Reset your password");
	}

	@Test
	void sendsNothingWhenTheTransactionIsRolledBack() {
		new TransactionTemplate(transactions).executeWithoutResult(transaction -> {
			events.publishEvent(codeCreated(CodePurpose.EMAIL_VERIFICATION));
			transaction.setRollbackOnly();
		});

		verify(mailSender, after(300).never()).send(any(MimeMessage.class));
	}

	@Test
	void theRequestDoesNotWaitForTheEmail() throws Exception {
		CountDownLatch release = new CountDownLatch(1);
		willAnswer(call -> release.await(5, TimeUnit.SECONDS)).given(mailSender).send(any(MimeMessage.class));

		publishInTransaction(codeCreated(CodePurpose.EMAIL_VERIFICATION));

		verify(mailSender, timeout(LIMIT.toMillis())).send(any(MimeMessage.class));
		assertThat(records().getFirst()).containsEntry("status", "PENDING");
		release.countDown();
		awaitStatus("SENT");
	}

	@Test
	void triesAgainAfterAFailure() throws Exception {
		willThrow(new MailSendException("busy")).willThrow(new MailSendException("busy")).willDoNothing()
				.given(mailSender).send(any(MimeMessage.class));

		publishInTransaction(codeCreated(CodePurpose.EMAIL_VERIFICATION));

		assertThat(awaitStatus("SENT")).containsEntry("attempt_count", 3);
	}

	@Test
	void givesUpAfterThreeTriesAndKeepsTheReason() throws Exception {
		willThrow(new MailSendException("x".repeat(600))).given(mailSender).send(any(MimeMessage.class));

		publishInTransaction(codeCreated(CodePurpose.EMAIL_VERIFICATION));

		assertThat(awaitStatus("FAILED")).containsEntry("attempt_count", 3)
				.containsEntry("last_error", "x".repeat(500));
	}

	@Test
	void doesNotRetryWhenTheMailServerRejectsOurPassword() throws Exception {
		willThrow(new MailAuthenticationException("wrong password")).given(mailSender).send(any(MimeMessage.class));

		publishInTransaction(codeCreated(CodePurpose.EMAIL_VERIFICATION));

		assertThat(awaitStatus("FAILED")).containsEntry("attempt_count", 1);
	}

	@Test
	void sendsNothingToAnAccountThatIsAlreadyDeleted() {
		jdbc.update("DELETE FROM users");

		publishInTransaction(codeCreated(CodePurpose.EMAIL_VERIFICATION));

		verify(mailSender, after(300).never()).send(any(MimeMessage.class));
		assertThat(records()).isEmpty();
	}

	@Test
	void stopsTryingWhenTheAccountIsDeleted() throws Exception {
		willAnswer(call -> {
			publishInTransaction(new AccountDeleted(ADDRESS));
			throw new MailSendException("busy");
		}).given(mailSender).send(any(MimeMessage.class));

		publishInTransaction(codeCreated(CodePurpose.EMAIL_VERIFICATION));

		verify(mailSender, after(500).times(1)).send(any(MimeMessage.class));
		assertThat(records()).isEmpty();
	}

	@Test
	void deletingAnAccountRemovesOnlyItsRecords() {
		insertRecord(ADDRESS, Instant.now());
		insertRecord("other@example.com", Instant.now());

		publishInTransaction(new AccountDeleted(ADDRESS));

		assertThat(records()).extracting(record -> record.get("recipient_email")).containsExactly("other@example.com");
	}

	@Test
	void recordsAreDeletedAfterThirtyDays() {
		insertRecord("old@example.com", Instant.now().minus(Duration.ofDays(31)));
		insertRecord("new@example.com", Instant.now().minus(Duration.ofDays(29)));

		listener.deleteOldRecords();

		assertThat(records()).extracting(record -> record.get("recipient_email")).containsExactly("new@example.com");
	}

	private CodeCreated codeCreated(CodePurpose purpose) {
		return new CodeCreated(userId, ADDRESS, purpose, "482913");
	}

	private void publishInTransaction(Object event) {
		new TransactionTemplate(transactions).executeWithoutResult(transaction -> events.publishEvent(event));
	}

	private Map<String, Object> awaitStatus(String status) throws InterruptedException {
		Instant end = Instant.now().plus(LIMIT);
		while (Instant.now().isBefore(end)) {
			List<Map<String, Object>> records = records();
			if (!records.isEmpty() && status.equals(records.getFirst().get("status"))) {
				return records.getFirst();
			}
			Thread.sleep(20);
		}
		throw new AssertionError("No email with status " + status + ", but " + records());
	}

	private List<Map<String, Object>> records() {
		return jdbc.queryForList("SELECT * FROM email_notifications");
	}

	private void insertRecord(String address, Instant createdAt) {
		jdbc.update("""
				INSERT INTO email_notifications (recipient_email, type, dedup_key, scheduled_at, created_at)
				VALUES (?, 'PASSWORD_RESET', ?, now(), ?::timestamptz)""", address, address, createdAt.toString());
	}

	private MimeMessage sentMessage() {
		ArgumentCaptor<MimeMessage> message = ArgumentCaptor.captor();
		verify(mailSender).send(message.capture());
		return message.getValue();
	}

	private static String bodyOf(MimeMessage message) throws Exception {
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		message.saveChanges();
		message.writeTo(body);
		return body.toString();
	}

}
