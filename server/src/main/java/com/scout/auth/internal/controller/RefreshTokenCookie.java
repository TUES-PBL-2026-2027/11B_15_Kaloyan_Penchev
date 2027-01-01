package com.scout.auth.internal.controller;

import java.time.Duration;

import com.scout.auth.internal.entity.RefreshSession;
import org.springframework.http.ResponseCookie;

final class RefreshTokenCookie {

	static final String NAME = "refresh_token";

	private RefreshTokenCookie() {
	}

	static String create(String token) {
		return build(token, RefreshSession.LIFETIME);
	}

	static String clear() {
		return build("", Duration.ZERO);
	}

	private static String build(String value, Duration maxAge) {
		return ResponseCookie.from(NAME, value)
				.httpOnly(true)
				.secure(true)
				.sameSite("Strict")
				.path("/api/auth")
				.maxAge(maxAge)
				.build()
				.toString();
	}

}
