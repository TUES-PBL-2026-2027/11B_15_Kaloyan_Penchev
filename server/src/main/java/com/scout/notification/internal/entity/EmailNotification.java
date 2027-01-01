package com.scout.notification.internal.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "email_notifications")
public class EmailNotification {

	@Id
	@GeneratedValue
	private UUID id;

	private UUID recipientUserId;

	private String recipientEmail;

	@Enumerated(EnumType.STRING)
	private EmailType type;

	private String dedupKey;

	@Enumerated(EnumType.STRING)
	private EmailStatus status;

	private int attemptCount;

	private Instant scheduledAt;

	private Instant sentAt;

	private String lastError;

	private Instant createdAt;

	protected EmailNotification() {
	}

	public EmailNotification(UUID recipientUserId, String recipientEmail, EmailType type, String dedupKey) {
		this.recipientUserId = recipientUserId;
		this.recipientEmail = recipientEmail;
		this.type = type;
		this.dedupKey = dedupKey;
		this.status = EmailStatus.PENDING;
		this.createdAt = Instant.now();
		this.scheduledAt = createdAt;
	}

	public UUID getId() {
		return id;
	}

}
