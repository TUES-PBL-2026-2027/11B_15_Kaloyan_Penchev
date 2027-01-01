package com.scout.personalization.internal.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.scout.company.api.CompanyApi;
import com.scout.company.api.CompanySummaryResponse;
import com.scout.personalization.internal.repository.CompanyFollowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RecommendationService {

	private static final int MAX_RECOMMENDATIONS = 20;

	private final CompanyFollowRepository follows;

	private final CompanyApi companies;

	RecommendationService(CompanyFollowRepository follows, CompanyApi companies) {
		this.follows = follows;
		this.companies = companies;
	}

	public List<CompanySummaryResponse> getRecommendations(UUID userId) {
		Set<UUID> followedIds = new HashSet<>(follows.findCompanyIds(userId));
		Taste taste = Taste.of(companies.findVisible(followedIds));
		List<CompanySummaryResponse> candidates = companies.findInAnySectorOrCountry(taste.sectors().keySet(),
				taste.countries().keySet());
		return taste.findMatches(candidates).stream()
				.filter(company -> !followedIds.contains(company.id()))
				.limit(MAX_RECOMMENDATIONS)
				.toList();
	}

}
