package com.scout.notification.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import com.scout.company.api.CodeAndNameResponse;
import com.scout.company.api.CompanySummaryResponse;
import com.scout.company.api.Country;
import com.scout.company.api.Sector;
import org.junit.jupiter.api.Test;

class EmailContentTests {

	private static final String WEBSITE = "https://scout.example";

	@Test
	void theDigestShowsEachCompanyWithALink() {
		CompanySummaryResponse company = company("AlphaPay", "Payments for shops");

		EmailContent email = EmailContent.forDigest(List.of(company), 0, WEBSITE);

		String link = WEBSITE + "/companies/" + company.id();
		assertThat(email.subject()).isEqualTo("New on Scout this week");
		assertThat(email.text()).contains("AlphaPay (Germany, Fintech)\nPayments for shops\n" + link,
				WEBSITE + "/profile").doesNotContain("more like these");
		assertThat(email.html()).contains("<a href=\"" + link + "\"", ">AlphaPay</a>", "Germany, Fintech",
				"Payments for shops", "href=\"" + WEBSITE + "/profile\"").doesNotContain("more like these");
	}

	@Test
	void theDigestSaysHowManyMoreThereAre() {
		EmailContent email = EmailContent.forDigest(List.of(company("AlphaPay", null)), 7, WEBSITE);

		assertThat(email.text()).contains("And 7 more like these.").doesNotContain("null");
		assertThat(email.html()).contains("And 7 more like these.").doesNotContain("null");
	}

	@Test
	void companyDataCannotAddHtml() {
		EmailContent email = EmailContent.forDigest(List.of(company("<b>Bold</b>", "<img src=x> 100% %s")), 0, WEBSITE);

		assertThat(email.html()).contains("&lt;b&gt;Bold&lt;/b&gt;", "&lt;img src=x&gt; 100% %s")
				.doesNotContain("<b>", "<img");
	}

	private static CompanySummaryResponse company(String name, String description) {
		return new CompanySummaryResponse(UUID.randomUUID(), name, description, null, (short) 2020,
				CodeAndNameResponse.of(Country.DE), null, List.of(CodeAndNameResponse.of(Sector.FINTECH)));
	}

}
