package com.scout.auth.internal.entity;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.scout.auth.api.event.CodePurpose;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "auth_tokens")
public class AuthToken {

	private static final int MAX_ATTEMPTS = 5;

	private static final Duration LIFETIME = Duration.ofMinutes(15);

	@Id
	@GeneratedValue
	private UUID id;

	private UUID userId;

	@Enumerated(EnumType.STRING)
	private CodePurpose purpose;

	private String tokenDigest;

	private int attemptCount;

	private Instant expiresAt;

	private Instant consumedAt;

	private Instant createdAt;

	protected AuthToken() {
	}

	public AuthToken(UUID userId, CodePurpose purpose, String tokenDigest) {
		this.userId = userId;
		this.purpose = purpose;
		this.tokenDigest = tokenDigest;
		this.createdAt = Instant.now();
		this.expiresAt = createdAt.plus(LIFETIME);
	}

	public String getTokenDigest() {
		return tokenDigest;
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
