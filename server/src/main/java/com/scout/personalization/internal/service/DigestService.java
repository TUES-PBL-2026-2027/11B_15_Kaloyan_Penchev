package com.scout.personalization.internal.service;

import java.util.List;
import java.util.regex.Pattern;

import com.scout.auth.api.AuthApi;
import com.scout.auth.api.DigestSubscriber;
import com.scout.company.api.CompanyApi;
import com.scout.company.api.CompanySummaryResponse;
import com.scout.company.event.CompaniesAdded;
import com.scout.personalization.event.DigestCreated;
import com.scout.personalization.internal.repository.CompanyFollowRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
class DigestService {

	private static final Logger log = LoggerFactory.getLogger(DigestService.class);

	private static final int MAX_COMPANIES = 10;

	private static final Pattern LINK = Pattern.compile("://|www\\.", Pattern.CASE_INSENSITIVE);

	private final AuthApi auth;

	private final CompanyApi companies;

	private final CompanyFollowRepository follows;

	private final ApplicationEventPublisher events;

	DigestService(AuthApi auth, CompanyApi companies, CompanyFollowRepository follows, ApplicationEventPublisher events) {
		this.auth = auth;
		this.companies = companies;
		this.follows = follows;
		this.events = events;
	}

	@Async
	@TransactionalEventListener
	void onCompaniesAdded(CompaniesAdded event) {
		List<CompanySummaryResponse> added = companies.findVisible(event.companyIds()).stream()
				.filter(company -> !containsLink(company.name()) && !containsLink(company.shortDescription()))
				.toList();
		for (DigestSubscriber subscriber : auth.findDigestSubscribers()) {
			try {
				if (auth.wantsDigest(subscriber.userId())) {
					createDigest(subscriber, added);
				}
			}
			catch (RuntimeException exception) {
				log.error("The digest for user {} failed", subscriber.userId(), exception);
			}
		}
	}

	private static boolean containsLink(String text) {
		return text != null && LINK.matcher(text).find();
	}

	private void createDigest(DigestSubscriber subscriber, List<CompanySummaryResponse> added) {
		CompanyRanker ranker = CompanyRanker.of(companies.findVisible(follows.findCompanyIds(subscriber.userId())));
		List<CompanySummaryResponse> matches = ranker.findMatches(added);
		if (!matches.isEmpty()) {
			List<CompanySummaryResponse> best = matches.stream().limit(MAX_COMPANIES).toList();
			events.publishEvent(new DigestCreated(subscriber.userId(), subscriber.email(), best,
					matches.size() - best.size()));
		}
	}

}
