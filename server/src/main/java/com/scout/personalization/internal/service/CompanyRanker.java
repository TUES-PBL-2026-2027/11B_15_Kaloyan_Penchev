package com.scout.personalization.internal.service;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.scout.company.api.CompanySummaryResponse;
import com.scout.company.api.Country;
import com.scout.company.api.Sector;

record CompanyRanker(Map<Sector, Long> sectors, Map<Country, Long> countries) {

	private static final int SECTOR_WEIGHT = 2;

	private static final Comparator<CompanySummaryResponse> NEWEST_FIRST = Comparator
			.comparing(CompanySummaryResponse::foundedYear, Comparator.nullsFirst(Comparator.naturalOrder()))
			.reversed()
			.thenComparing(CompanySummaryResponse::name)
			.thenComparing(CompanySummaryResponse::id);

	static CompanyRanker of(Collection<CompanySummaryResponse> followed) {
		return new CompanyRanker(count(followed.stream().flatMap(CompanyRanker::sectorsOf)),
				count(followed.stream().map(CompanyRanker::countryOf)));
	}

	List<CompanySummaryResponse> findMatches(Collection<CompanySummaryResponse> companies) {
		return companies.stream()
				.filter(company -> pointsFor(company) > 0)
				.sorted(Comparator.comparingLong(this::pointsFor).reversed().thenComparing(NEWEST_FIRST))
				.toList();
	}

	private long pointsFor(CompanySummaryResponse company) {
		long sectorPoints = sectorsOf(company).mapToLong(sector -> sectors.getOrDefault(sector, 0L)).sum();
		return SECTOR_WEIGHT * sectorPoints + countries.getOrDefault(countryOf(company), 0L);
	}

	private static Stream<Sector> sectorsOf(CompanySummaryResponse company) {
		return company.sectors().stream().map(sector -> Sector.valueOf(sector.code())).filter(sector -> sector != Sector.OTHER);
	}

	private static Country countryOf(CompanySummaryResponse company) {
		return Country.valueOf(company.country().code());
	}

	private static <T> Map<T, Long> count(Stream<T> values) {
		return values.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
	}

}
