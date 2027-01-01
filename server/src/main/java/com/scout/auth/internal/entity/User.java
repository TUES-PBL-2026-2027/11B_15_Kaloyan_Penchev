package com.scout.auth.internal.entity;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "users")
public class User {

	private static final int MAX_FAILED_LOGINS = 5;

	private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

	@Id
	@GeneratedValue
	private UUID id;

	private String email;

	private String passwordHash;

	private Instant emailVerifiedAt;

	private int failedLoginAttempts;

	private Instant lockedUntil;

	@CreationTimestamp
	private Instant createdAt;

	@UpdateTimestamp
	private Instant updatedAt;

	protected User() {
	}

	public User(String email, String passwordHash) {
		this.email = email;
		this.passwordHash = passwordHash;
	}

	public UUID getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public boolean isVerified() {
		return emailVerifiedAt != null;
	}

	public void verify() {
		this.emailVerifiedAt = Instant.now();
	}

	public void changePassword(String passwordHash) {
		this.passwordHash = passwordHash;
		clearFailedLogins();
	}

	public boolean isLocked() {
		return lockedUntil != null && lockedUntil.isAfter(Instant.now());
	}

	public void recordFailedLogin() {
		failedLoginAttempts++;
		if (failedLoginAttempts >= MAX_FAILED_LOGINS) {
			lockedUntil = Instant.now().plus(LOCK_DURATION);
			failedLoginAttempts = 0;
		}
	}

	public void clearFailedLogins() {
		failedLoginAttempts = 0;
		lockedUntil = null;
	}

}
