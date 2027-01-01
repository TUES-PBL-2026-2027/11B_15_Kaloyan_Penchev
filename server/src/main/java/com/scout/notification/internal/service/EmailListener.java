package com.scout.notification.internal.service;

import com.scout.auth.event.AccountDeleted;
import com.scout.auth.event.CodeCreated;
import com.scout.notification.internal.entity.EmailType;
import com.scout.personalization.event.DigestCreated;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnBooleanProperty("scout.notification.enabled")
class EmailListener {

	private final EmailService emails;

	private final String websiteUrl;

	EmailListener(EmailService emails, @Value("${scout.notification.website-url}") String websiteUrl) {
		this.emails = emails;
		this.websiteUrl = websiteUrl;
	}

	@Async
	@TransactionalEventListener
	void onCodeCreated(CodeCreated event) {
		switch (event.purpose()) {
			case EMAIL_VERIFICATION -> emails.send(event.userId(), event.email(), EmailType.EMAIL_VERIFICATION,
					EmailContent.forVerification(event.code()));
			case PASSWORD_RESET -> emails.send(event.userId(), event.email(), EmailType.PASSWORD_RESET,
					EmailContent.forPasswordReset(event.code()));
		}
	}

	@EventListener
	void onDigestCreated(DigestCreated event) {
		emails.send(event.userId(), event.email(), EmailType.WEEKLY_DIGEST,
				EmailContent.forDigest(event.bestMatches(), event.moreMatches(), websiteUrl));
	}

	@EventListener
	void onAccountDeleted(AccountDeleted event) {
		emails.deleteRecordsOf(event.email());
	}

	@Scheduled(cron = "0 0 4 * * *", zone = "Europe/Sofia")
	void deleteOldRecords() {
		emails.deleteOldRecords();
	}

}
