package com.scout.company.internal.repository;

import java.util.Collection;
import java.util.Locale;
import java.util.UUID;

import com.scout.company.api.Country;
import com.scout.company.api.Sector;
import com.scout.company.internal.entity.Company;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.query.EscapeCharacter;

/** The conditions of the feed. Each one becomes a part of the SQL WHERE clause. */
public final class CompanyFilters {

	private CompanyFilters() {
	}

	public static Specification<Company> visible() {
		return (company, query, builder) -> builder.isFalse(company.get("hidden"));
	}

	public static Specification<Company> nameContains(String text) {
		// Escaping makes % and _ ordinary characters instead of wildcards
		String pattern = "%" + EscapeCharacter.DEFAULT.escape(text.toLowerCase(Locale.ROOT)) + "%";
		return (company, query, builder) -> builder.like(builder.lower(company.get("name")), pattern,
				EscapeCharacter.DEFAULT.getEscapeCharacter());
	}

	public static Specification<Company> inAnySector(Collection<Sector> sectors) {
		return (company, query, builder) -> builder.or(sectors.stream()
				.map(sector -> builder.isMember(sector, company.<Collection<Sector>>get("sectors")))
				.toArray(Predicate[]::new));
	}

	public static Specification<Company> inAnyCountry(Collection<Country> countries) {
		return (company, query, builder) -> company.get("country").in(countries);
	}

	public static Specification<Company> inCity(UUID cityId) {
		return (company, query, builder) -> builder.equal(company.get("city").get("id"), cityId);
	}

}
