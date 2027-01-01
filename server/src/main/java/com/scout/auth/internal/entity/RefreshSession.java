package com.scout.auth.internal.entity;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "refresh_sessions")
public class RefreshSession {

	public static final Duration LIFETIME = Duration.ofDays(30);

	@Id
	@GeneratedValue
	private UUID id;

	private UUID userId;

	private String tokenHash;

	private Instant createdAt;

	private Instant expiresAt;

	private Instant lastUsedAt;

	private Instant revokedAt;

	protected RefreshSession() {
	}

	public RefreshSession(UUID userId, String tokenHash) {
		this.userId = userId;
		this.tokenHash = tokenHash;
		this.createdAt = Instant.now();
		this.expiresAt = createdAt.plus(LIFETIME);
	}

	public UUID getUserId() {
		return userId;
	}

	public boolean isActive() {
		return revokedAt == null && expiresAt.isAfter(Instant.now());
	}

	public void use() {
		lastUsedAt = Instant.now();
	}

	public void revoke() {
		if (revokedAt == null) {
			revokedAt = Instant.now();
		}
	}

}
