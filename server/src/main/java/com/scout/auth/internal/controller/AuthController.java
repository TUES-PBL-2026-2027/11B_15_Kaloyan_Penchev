package com.scout.auth.internal.controller;

import com.scout.auth.internal.dto.request.EmailRequest;
import com.scout.auth.internal.dto.request.LoginRequest;
import com.scout.auth.internal.dto.request.RegisterRequest;
import com.scout.auth.internal.dto.request.ResetPasswordRequest;
import com.scout.auth.internal.dto.request.VerifyRequest;
import com.scout.auth.internal.dto.response.AccessTokenResponse;
import com.scout.auth.internal.security.AccessTokens;
import com.scout.auth.internal.service.AccountService;
import com.scout.auth.internal.service.SessionService;
import com.scout.auth.internal.service.SessionTokens;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
class AuthController {

	private final AccountService accounts;

	private final SessionService sessions;

	AuthController(AccountService accounts, SessionService sessions) {
		this.accounts = accounts;
		this.sessions = sessions;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Create an account and send a verification code")
	void register(@Valid @RequestBody RegisterRequest request) {
		try {
			accounts.register(request);
		}
		catch (DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This email is already registered", exception);
		}
	}

	@PostMapping("/verify")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Confirm the email address with the code and the password")
	void verify(@Valid @RequestBody VerifyRequest request) {
		accounts.verify(request);
	}

	@PostMapping("/resend-code")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Send another verification code, at most once a minute")
	void resendCode(@Valid @RequestBody EmailRequest request) {
		accounts.resendCode(request.email());
	}

	@PostMapping("/login")
	@Operation(summary = "Sign in. The refresh token is returned in a cookie")
	ResponseEntity<AccessTokenResponse> login(@Valid @RequestBody LoginRequest request) {
		SessionTokens tokens = sessions.login(request.email(), request.password());
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, RefreshTokenCookie.create(tokens.refreshToken()))
				.body(response(tokens.accessToken()));
	}

	@PostMapping("/refresh")
	@Operation(summary = "Get a new access token with the cookie")
	AccessTokenResponse refresh(@Parameter(hidden = true) @CookieValue(name = RefreshTokenCookie.NAME,
			defaultValue = "") String refreshToken) {
		return response(sessions.refresh(refreshToken));
	}

	@PostMapping("/logout")
	@Operation(summary = "Sign out")
	ResponseEntity<Void> logout(@Parameter(hidden = true) @CookieValue(name = RefreshTokenCookie.NAME,
			defaultValue = "") String refreshToken) {
		sessions.logout(refreshToken);
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, RefreshTokenCookie.clear()).build();
	}

	@PostMapping("/forgot-password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Send a password reset code. The answer is the same for unknown addresses")
	void forgotPassword(@Valid @RequestBody EmailRequest request) {
		accounts.forgotPassword(request.email());
	}

	@PostMapping("/reset-password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Choose a new password with the code. Signs out all devices")
	void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
		accounts.resetPassword(request);
	}

	private static AccessTokenResponse response(String accessToken) {
		return new AccessTokenResponse(accessToken, AccessTokens.LIFETIME.toSeconds());
	}

}
