package com.scout.notification.internal.service;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.scout.company.api.CodeAndNameResponse;
import com.scout.company.api.CompanySummaryResponse;
import org.springframework.web.util.HtmlUtils;

record EmailContent(String subject, String text, String html) {

	static EmailContent forVerification(String code) {
		return forCode(code, "Confirm your email address", "Enter this code to finish creating your Scout account:",
				"If you did not sign up for Scout, you can ignore this email.");
	}

	static EmailContent forPasswordReset(String code) {
		return forCode(code, "Reset your password", "Enter this code to choose a new password:",
				"If you did not ask for this, you can ignore this email. Your password stays the same.");
	}

	static EmailContent forDigest(List<CompanySummaryResponse> companies, int moreCompanies, String websiteUrl) {
		String title = "New on Scout this week";
		String more = moreCompanies == 0 ? "" : "And %d more like these.".formatted(moreCompanies);
		String text = """
				%s

				These new companies are similar to the ones you follow:

				%s
				%s

				You get this email because you turned on the weekly digest.
				Turn it off in your profile: %s/profile

				Scout
				""".formatted(title, companies.stream().map(company -> toText(company, websiteUrl))
				.collect(Collectors.joining("\n")), more, websiteUrl);
		String html = """
				<p style="margin:0 0 24px;font-size:16px;line-height:1.5">These new companies are similar to the ones
				you follow:</p>
				%s
				<p style="margin:0 0 24px;font-size:16px;line-height:1.5">%s</p>
				<p style="margin:0;font-size:14px;line-height:1.5;color:#525252">You get this email because you turned on
				the weekly digest. <a href="%s/profile" style="color:#1659a3">Turn it off in your profile</a>.</p>
				""".formatted(companies.stream().map(company -> toHtml(company, websiteUrl)).collect(Collectors.joining()),
				more, websiteUrl);
		return new EmailContent(title, text, page(title, html));
	}

	private static EmailContent forCode(String code, String title, String instruction, String ignoreNote) {
		String text = """
				%s

				%s

				%s

				The code works for 15 minutes. Do not share it with anyone.

				%s

				Scout
				""".formatted(title, instruction, code, ignoreNote);
		String html = """
				<p style="margin:0 0 24px;font-size:16px;line-height:1.5">%s</p>
				<p style="margin:0 0 24px;padding:16px;background:#f3f5f7;border-radius:8px;text-align:center;
					font-size:32px;font-weight:bold;letter-spacing:8px">%s</p>
				<p style="margin:0 0 12px;font-size:14px;line-height:1.5">The code works for 15 minutes.
				Do not share it with anyone.</p>
				<p style="margin:0;font-size:14px;line-height:1.5;color:#525252">%s</p>
				""".formatted(instruction, code, ignoreNote);
		return new EmailContent(title, text, page(title, html));
	}

	private static String page(String title, String content) {
		return """
				<!DOCTYPE html>
				<html lang="en">
				<body style="margin:0;padding:32px 16px;background:#f3f5f7;font-family:Arial,sans-serif;color:#161616">
				<table role="presentation" align="center" cellpadding="0" cellspacing="0"
					style="width:100%%;max-width:480px;background:#ffffff;border-radius:12px">
				<tr><td style="padding:32px">
				<p style="margin:0 0 24px;font-size:18px;font-weight:bold;color:#1659a3">Scout</p>
				<h1 style="margin:0 0 12px;font-size:22px">%s</h1>
				%s
				</td></tr>
				</table>
				</body>
				</html>
				""".formatted(title, content);
	}

	private static String toText(CompanySummaryResponse company, String websiteUrl) {
		return """
				%s (%s)
				%s
				%s
				""".formatted(company.name(), labelsOf(company), descriptionOf(company), linkTo(company, websiteUrl));
	}

	private static String toHtml(CompanySummaryResponse company, String websiteUrl) {
		return """
				<p style="margin:0 0 20px;font-size:14px;line-height:1.5">
				<a href="%s" style="font-size:16px;font-weight:bold;color:#1659a3">%s</a><br>
				<span style="color:#525252">%s</span><br>
				%s</p>
				""".formatted(linkTo(company, websiteUrl), HtmlUtils.htmlEscape(company.name()),
				HtmlUtils.htmlEscape(labelsOf(company)), HtmlUtils.htmlEscape(descriptionOf(company)));
	}

	private static String labelsOf(CompanySummaryResponse company) {
		return Stream.concat(Stream.of(company.country()), company.sectors().stream())
				.map(CodeAndNameResponse::name)
				.collect(Collectors.joining(", "));
	}

	private static String descriptionOf(CompanySummaryResponse company) {
		return company.shortDescription() == null ? "" : company.shortDescription();
	}

	private static String linkTo(CompanySummaryResponse company, String websiteUrl) {
		return websiteUrl + "/companies/" + company.id();
	}

}
