package com.scout.auth.internal.controller;

import java.util.UUID;

import com.scout.auth.internal.dto.request.DeleteAccountRequest;
import com.scout.auth.internal.dto.request.UpdateProfileRequest;
import com.scout.auth.internal.dto.response.ProfileResponse;
import com.scout.auth.internal.service.AccountService;
import com.scout.auth.internal.service.ProfileService;
import com.scout.shared.OpenApiConfiguration;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
@Tag(name = "Profile")
@SecurityRequirement(name = OpenApiConfiguration.ACCESS_TOKEN)
class ProfileController {

	private final ProfileService profiles;

	private final AccountService accounts;

	ProfileController(ProfileService profiles, AccountService accounts) {
		this.profiles = profiles;
		this.accounts = accounts;
	}

	@GetMapping
	@Operation(summary = "Get my profile")
	ProfileResponse getProfile(@AuthenticationPrincipal Jwt token) {
		return profiles.getProfile(userId(token));
	}

	@PatchMapping
	@Operation(summary = "Change my name or the weekly digest. Fields left out stay the same")
	ProfileResponse updateProfile(@AuthenticationPrincipal Jwt token, @Valid @RequestBody UpdateProfileRequest request) {
		return profiles.updateProfile(userId(token), request);
	}

	@DeleteMapping
	@Operation(summary = "Delete my account and everything that belongs to it")
	ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal Jwt token,
			@Valid @RequestBody DeleteAccountRequest request) {
		accounts.delete(userId(token), request.password());
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, RefreshTokenCookie.clear()).build();
	}

	private static UUID userId(Jwt token) {
		return UUID.fromString(token.getSubject());
	}

}
