package com.scout.notification.internal.repository;

import java.time.Instant;
import java.util.UUID;

import com.scout.notification.internal.entity.EmailNotification;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public interface EmailNotificationRepository extends Repository<EmailNotification, UUID> {

	EmailNotification save(EmailNotification email);

	@Modifying
	@Query("update EmailNotification email set email.attemptCount = email.attemptCount + 1 where email.id = :id")
	int recordAttempt(UUID id);

	@Modifying
	@Query("""
			update EmailNotification email set email.status = EmailStatus.SENT, email.sentAt = :time
			where email.id = :id""")
	void markSent(UUID id, Instant time);

	@Modifying
	@Query("""
			update EmailNotification email set email.status = EmailStatus.FAILED, email.lastError = :error
			where email.id = :id""")
	void markFailed(UUID id, String error);

	@Modifying
	@Query("delete from EmailNotification email where email.recipientEmail = :address")
	void deleteByRecipient(String address);

	@Modifying
	@Query("delete from EmailNotification email where email.createdAt < :time")
	void deleteCreatedBefore(Instant time);

}
