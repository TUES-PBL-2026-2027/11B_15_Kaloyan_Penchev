package com.scout.notification.internal.service;

import com.scout.auth.event.AccountDeleted;
import com.scout.auth.event.CodeCreated;
import com.scout.notification.internal.entity.EmailType;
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

	EmailListener(EmailService emails) {
		this.emails = emails;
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
	void onAccountDeleted(AccountDeleted event) {
		emails.deleteRecordsOf(event.email());
	}

	@Scheduled(cron = "0 0 4 * * *", zone = "Europe/Sofia")
	void deleteOldRecords() {
		emails.deleteOldRecords();
	}

}
