package com.scout.notification.internal.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.scout.notification.internal.entity.EmailNotification;
import com.scout.notification.internal.entity.EmailType;
import com.scout.notification.internal.repository.EmailNotificationRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
class EmailService {

	private static final Logger log = LoggerFactory.getLogger(EmailService.class);

	private static final int MAX_RETRIES = 2;

	private static final int MAX_ERROR_LENGTH = 500;

	private static final Duration KEEP_RECORDS = Duration.ofDays(30);

	private final JavaMailSender mailSender;

	private final EmailNotificationRepository records;

	private final RetryTemplate retries;

	private final String from;

	EmailService(JavaMailSender mailSender, EmailNotificationRepository records,
			@Value("${scout.notification.from}") String from,
			@Value("${scout.notification.retry-delay}") Duration retryDelay) {
		this.mailSender = mailSender;
		this.records = records;
		this.from = from;
		this.retries = new RetryTemplate(RetryPolicy.builder()
				.maxRetries(MAX_RETRIES)
				.delay(retryDelay)
				.multiplier(2)
				.includes(MailException.class)
				.excludes(MailAuthenticationException.class, MailParseException.class, MailPreparationException.class)
				.build());
	}

	void send(UUID userId, String address, EmailType type, EmailContent content) {
		UUID id;
		try {
			id = records.save(new EmailNotification(userId, address, type, type + ":" + UUID.randomUUID())).getId();
		}
		catch (DataIntegrityViolationException exception) {
			log.info("An email was not sent, because its account was deleted");
			return;
		}
		try {
			if (retries.execute(() -> sendOnce(id, address, content))) {
				records.markSent(id, Instant.now());
			}
		}
		catch (RetryException exception) {
			log.warn("Email {} could not be sent: {}", id, exception.getCause().getClass().getSimpleName());
			records.markFailed(id, shorten(String.valueOf(exception.getCause().getMessage())));
		}
	}

	void deleteRecordsOf(String address) {
		records.deleteByRecipient(address);
	}

	void deleteOldRecords() {
		records.deleteCreatedBefore(Instant.now().minus(KEEP_RECORDS));
	}

	private boolean sendOnce(UUID id, String address, EmailContent content) throws MessagingException {
		boolean accountStillExists = records.recordAttempt(id) > 0;
		if (accountStillExists) {
			mailSender.send(createMessage(address, content));
		}
		return accountStillExists;
	}

	private MimeMessage createMessage(String address, EmailContent content) throws MessagingException {
		MimeMessage message = mailSender.createMimeMessage();
		MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
		helper.setFrom(from);
		helper.setTo(address);
		helper.setSubject(content.subject());
		helper.setText(content.text(), content.html());
		return message;
	}

	private static String shorten(String error) {
		return error.length() <= MAX_ERROR_LENGTH ? error : error.substring(0, MAX_ERROR_LENGTH);
	}

}
