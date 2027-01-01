package com.scout.personalization.internal.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.scout.company.api.CompanyApi;
import com.scout.company.api.CompanySummaryResponse;
import com.scout.personalization.internal.repository.CompanyFollowRepository;
import com.scout.shared.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class FollowService {

	private final CompanyFollowRepository follows;

	private final CompanyApi companies;

	FollowService(CompanyFollowRepository follows, CompanyApi companies) {
		this.follows = follows;
		this.companies = companies;
	}

	@Transactional(readOnly = true)
	public List<CompanySummaryResponse> getFollowedCompanies(UUID userId) {
		List<UUID> ids = follows.findCompanyIds(userId);
		Map<UUID, CompanySummaryResponse> companiesById = companies.findVisible(ids).stream()
				.collect(Collectors.toMap(CompanySummaryResponse::id, Function.identity()));
		return ids.stream().map(companiesById::get).filter(Objects::nonNull).toList();
	}

	public void follow(UUID userId, UUID companyId) {
		if (!companies.isVisible(companyId)) {
			throw new NotFoundException("Company not found");
		}
		try {
			follows.add(userId, companyId);
		}
		catch (DataIntegrityViolationException accountWasDeleted) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "You need to sign in");
		}
	}

	public void unfollow(UUID userId, UUID companyId) {
		follows.remove(userId, companyId);
	}

}
