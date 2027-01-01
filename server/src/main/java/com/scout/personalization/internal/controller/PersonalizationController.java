package com.scout.personalization.internal.controller;

import java.util.List;
import java.util.UUID;

import com.scout.company.api.CompanySummaryResponse;
import com.scout.personalization.internal.service.FollowService;
import com.scout.personalization.internal.service.RecommendationService;
import com.scout.shared.OpenApiConfiguration;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Personalization")
@SecurityRequirement(name = OpenApiConfiguration.ACCESS_TOKEN)
class PersonalizationController {

	private final FollowService follows;

	private final RecommendationService recommendations;

	PersonalizationController(FollowService follows, RecommendationService recommendations) {
		this.follows = follows;
		this.recommendations = recommendations;
	}

	@GetMapping("/follows")
	@Operation(summary = "List the companies I follow, newest follow first")
	List<CompanySummaryResponse> getFollowedCompanies(@AuthenticationPrincipal Jwt token) {
		return follows.getFollowedCompanies(userId(token));
	}

	@PutMapping("/follows/{companyId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Follow a company")
	void follow(@AuthenticationPrincipal Jwt token, @PathVariable UUID companyId) {
		follows.follow(userId(token), companyId);
	}

	@DeleteMapping("/follows/{companyId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Stop following a company")
	void unfollow(@AuthenticationPrincipal Jwt token, @PathVariable UUID companyId) {
		follows.unfollow(userId(token), companyId);
	}

	@GetMapping("/recommendations")
	@Operation(summary = "List up to 20 companies similar to the ones I follow, best match first")
	List<CompanySummaryResponse> getRecommendations(@AuthenticationPrincipal Jwt token) {
		return recommendations.getRecommendations(userId(token));
	}

	private static UUID userId(Jwt token) {
		return UUID.fromString(token.getSubject());
	}

}
