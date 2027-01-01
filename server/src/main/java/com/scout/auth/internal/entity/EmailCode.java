package com.scout.auth.internal.entity;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.scout.auth.event.CodePurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "auth_tokens")
public class EmailCode {

	private static final int MAX_ATTEMPTS = 5;

	private static final Duration LIFETIME = Duration.ofMinutes(15);

	@Id
	@GeneratedValue
	private UUID id;

	private UUID userId;

	@Enumerated(EnumType.STRING)
	private CodePurpose purpose;

	@Column(name = "token_digest")
	private String codeHash;

	private int attemptCount;

	private Instant expiresAt;

	private Instant consumedAt;

	private Instant createdAt;

	protected EmailCode() {
	}

	public EmailCode(UUID userId, CodePurpose purpose, String codeHash) {
		this.userId = userId;
		this.purpose = purpose;
		this.codeHash = codeHash;
		this.createdAt = Instant.now();
		this.expiresAt = createdAt.plus(LIFETIME);
	}

	public String getCodeHash() {
		return codeHash;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public boolean isUsable() {
		return consumedAt == null && attemptCount < MAX_ATTEMPTS && expiresAt.isAfter(Instant.now());
	}

	public void recordFailedAttempt() {
		attemptCount++;
	}

	public void consume() {
		consumedAt = Instant.now();
	}

}
