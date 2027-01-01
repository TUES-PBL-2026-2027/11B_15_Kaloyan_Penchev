package com.scout.personalization.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import com.scout.auth.api.AuthApi;
import com.scout.auth.api.DigestSubscriber;
import com.scout.company.api.CodeAndNameResponse;
import com.scout.company.api.CompanyApi;
import com.scout.company.api.CompanySummaryResponse;
import com.scout.company.api.Country;
import com.scout.company.api.Sector;
import com.scout.company.event.CompaniesAdded;
import com.scout.personalization.event.DigestCreated;
import com.scout.personalization.internal.repository.CompanyFollowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class DigestServiceTests {

	private static final DigestSubscriber MARIA = new DigestSubscriber(UUID.randomUUID(), "maria@example.com");

	private static final DigestSubscriber IVAN = new DigestSubscriber(UUID.randomUUID(), "ivan@example.com");

	private final AuthApi auth = mock();

	private final CompanyApi companies = mock();

	private final CompanyFollowRepository follows = mock();

	private final ApplicationEventPublisher events = mock();

	private final DigestService digests = new DigestService(auth, companies, follows, events);

	@BeforeEach
	void mariaFollowsAGermanFintech() {
		given(auth.findDigestSubscribers()).willReturn(List.of(MARIA));
		given(auth.wantsDigest(any())).willReturn(true);
		follow(MARIA, company("Followed", Country.DE, Sector.FINTECH));
	}

	@Test
	void picksTheMostSimilarNewCompanies() {
		CompanySummaryResponse german = company("German retail", Country.DE, Sector.COMMERCE_RETAIL);
		CompanySummaryResponse polish = company("Polish fintech", Country.PL, Sector.FINTECH);
		CompanySummaryResponse both = company("German fintech", Country.DE, Sector.FINTECH);

		add(german, company("Polish retail", Country.PL, Sector.COMMERCE_RETAIL), polish, both);

		assertThat(created()).containsExactly(
				new DigestCreated(MARIA.userId(), MARIA.email(), List.of(both, polish, german), 0));
	}

	@Test
	void showsTenAndCountsTheRest() {
		add(IntStream.range(0, 13).mapToObj(number -> company("Company " + number, Country.DE, Sector.FINTECH))
				.toArray(CompanySummaryResponse[]::new));

		DigestCreated digest = created().getFirst();
		assertThat(digest.bestMatches()).hasSize(10);
		assertThat(digest.moreMatches()).isEqualTo(3);
	}

	@Test
	void sendsNothingWithoutMatchesOrFollows() {
		given(auth.findDigestSubscribers()).willReturn(List.of(MARIA, IVAN));

		add(company("Polish retail", Country.PL, Sector.COMMERCE_RETAIL));

		verify(events, never()).publishEvent(any(Object.class));
	}

	@Test
	void sendsNothingToSomeoneWhoJustTurnedItOff() {
		given(auth.wantsDigest(MARIA.userId())).willReturn(false);

		add(company("German fintech", Country.DE, Sector.FINTECH));

		verify(events, never()).publishEvent(any(Object.class));
	}

	@Test
	void leavesOutCompaniesWhoseTextContainsALink() {
		CompanySummaryResponse safe = company("German fintech", Country.DE, Sector.FINTECH);

		add(company("Visit https://evil.example", Country.DE, Sector.FINTECH), safe,
				company("Evil", "Sign in again at WWW.evil.example", Country.DE, Sector.FINTECH));

		assertThat(created()).containsExactly(new DigestCreated(MARIA.userId(), MARIA.email(), List.of(safe), 0));
	}

	@Test
	void oneFailureDoesNotStopTheOthers() {
		given(auth.findDigestSubscribers()).willReturn(List.of(IVAN, MARIA));
		given(follows.findCompanyIds(IVAN.userId())).willThrow(new IllegalStateException("broken"));

		add(company("German fintech", Country.DE, Sector.FINTECH));

		assertThat(created()).extracting(DigestCreated::email).containsExactly(MARIA.email());
	}

	private void follow(DigestSubscriber user, CompanySummaryResponse company) {
		given(follows.findCompanyIds(user.userId())).willReturn(List.of(company.id()));
		given(companies.findVisible(List.of(company.id()))).willReturn(List.of(company));
	}

	private void add(CompanySummaryResponse... added) {
		List<UUID> ids = List.of(added).stream().map(CompanySummaryResponse::id).toList();
		given(companies.findVisible(ids)).willReturn(List.of(added));
		digests.onCompaniesAdded(new CompaniesAdded(ids));
	}

	private List<DigestCreated> created() {
		ArgumentCaptor<Object> event = ArgumentCaptor.captor();
		verify(events).publishEvent(event.capture());
		return event.getAllValues().stream().map(DigestCreated.class::cast).toList();
	}

	private static CompanySummaryResponse company(String name, Country country, Sector sector) {
		return company(name, null, country, sector);
	}

	private static CompanySummaryResponse company(String name, String description, Country country, Sector sector) {
		return new CompanySummaryResponse(UUID.randomUUID(), name, description, null, (short) 2020,
				CodeAndNameResponse.of(country), null, List.of(CodeAndNameResponse.of(sector)));
	}

}
