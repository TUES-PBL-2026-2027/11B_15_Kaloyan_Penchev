package com.scout.ingestion.internal.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.scout.company.api.Country;
import com.scout.company.api.ImportedCity;
import com.scout.company.api.ImportedCompany;
import com.scout.ingestion.internal.wikidata.WikidataCity;
import com.scout.ingestion.internal.wikidata.WikidataCompany;
import com.scout.ingestion.internal.wikidata.WikidataCountries;
import org.springframework.web.util.UriUtils;

final class ImportMapper {

	private static final int FIRST_YEAR = 2015;

	private static final int MAX_COMPANY_NAME = 160;

	private static final int MAX_DESCRIPTION = 300;

	private static final int MAX_URL = 500;

	private static final int MAX_DOMAIN = 253;

	private static final int MAX_CITY_NAME = 100;

	private static final Pattern EXCLUDED_TYPES = Pattern.compile(
			"school|universit|college|library|museum|hotel|theat|orchestra|nonprofit|association|hospital|gallery"
					+ "|faculty|educational|academ|political|foundation|government|football|sports club"
					+ "|radio station|television",
			Pattern.CASE_INSENSITIVE);

	private static final Pattern WEBSITE = Pattern.compile("https?://([^/?#:@\\s]+)[^\\s]*", Pattern.CASE_INSENSITIVE);

	private static final Pattern POSITION = Pattern.compile("POINT\\((-?[\\d.]+) (-?[\\d.]+)\\)",
			Pattern.CASE_INSENSITIVE);

	private ImportMapper() {
	}

	static Optional<ImportedCompany> toCompany(WikidataCompany company) {
		if (company.types() != null && EXCLUDED_TYPES.matcher(company.types()).find()) {
			return Optional.empty();
		}
		String domain = domainOf(company.website());
		int foundedYear = Integer.parseInt(company.foundedYear());
		if (domain == null || foundedYear < FIRST_YEAR || foundedYear > Year.now().getValue()
				|| !fits(company.name(), MAX_COMPANY_NAME)) {
			return Optional.empty();
		}
		String cityId = company.cityId() == null || WikidataCountries.contains(company.cityId()) ? null
				: company.cityId();
		return Optional.of(new ImportedCompany(company.id(), domain, company.name(), shorten(company.description()),
				company.website(), logoUrl(company.logo()), linkedinUrl(company.linkedin()), (short) foundedYear,
				Country.valueOf(company.countryCode()), cityId,
				SectorClassifier.classify(company.industries(), company.description())));
	}

	static Optional<ImportedCity> toCity(WikidataCity city) {
		Matcher position = POSITION.matcher(city.position());
		if (!fits(city.name(), MAX_CITY_NAME) || !position.matches()) {
			return Optional.empty();
		}
		return Optional.of(new ImportedCity(city.id(), city.name(), Country.valueOf(city.countryCode()),
				coordinate(position.group(2)), coordinate(position.group(1))));
	}

	private static String domainOf(String website) {
		if (!fits(website, MAX_URL)) {
			return null;
		}
		Matcher matcher = WEBSITE.matcher(website);
		if (!matcher.matches()) {
			return null;
		}
		String host = matcher.group(1).toLowerCase(Locale.ROOT);
		String domain = host.startsWith("www.") ? host.substring(4) : host;
		return domain.contains(".") && domain.length() <= MAX_DOMAIN ? domain : null;
	}

	private static String logoUrl(String logo) {
		return fits(logo, MAX_URL) ? logo.replaceFirst("^http://", "https://") : null;
	}

	private static String linkedinUrl(String id) {
		if (id == null) {
			return null;
		}
		String url = "https://www.linkedin.com/company/" + UriUtils.encodePathSegment(id, StandardCharsets.UTF_8);
		return fits(url, MAX_URL) ? url : null;
	}

	private static String shorten(String description) {
		if (description == null || fits(description, MAX_DESCRIPTION)) {
			return description;
		}
		return description.substring(0, MAX_DESCRIPTION - 1).strip() + "…";
	}

	private static BigDecimal coordinate(String value) {
		return new BigDecimal(value).setScale(6, RoundingMode.HALF_UP);
	}

	private static boolean fits(String value, int maxLength) {
		return value != null && value.length() <= maxLength;
	}

}
