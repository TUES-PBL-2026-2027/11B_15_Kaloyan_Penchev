package com.scout.notification.internal.service;

record EmailContent(String subject, String text, String html) {

	static EmailContent forVerification(String code) {
		return create(code, "Confirm your email address", "Enter this code to finish creating your Scout account:",
				"If you did not sign up for Scout, you can ignore this email.");
	}

	static EmailContent forPasswordReset(String code) {
		return create(code, "Reset your password", "Enter this code to choose a new password:",
				"If you did not ask for this, you can ignore this email. Your password stays the same.");
	}

	private static EmailContent create(String code, String title, String instruction, String ignoreNote) {
		String text = """
				%s

				%s

				%s

				The code works for 15 minutes. Do not share it with anyone.

				%s

				Scout
				""".formatted(title, instruction, code, ignoreNote);
		String html = """
				<!DOCTYPE html>
				<html lang="en">
				<body style="margin:0;padding:32px 16px;background:#f3f5f7;font-family:Arial,sans-serif;color:#161616">
				<table role="presentation" align="center" cellpadding="0" cellspacing="0"
					style="width:100%%;max-width:480px;background:#ffffff;border-radius:12px">
				<tr><td style="padding:32px">
				<p style="margin:0 0 24px;font-size:18px;font-weight:bold;color:#1659a3">Scout</p>
				<h1 style="margin:0 0 12px;font-size:22px">%s</h1>
				<p style="margin:0 0 24px;font-size:16px;line-height:1.5">%s</p>
				<p style="margin:0 0 24px;padding:16px;background:#f3f5f7;border-radius:8px;text-align:center;
					font-size:32px;font-weight:bold;letter-spacing:8px">%s</p>
				<p style="margin:0 0 12px;font-size:14px;line-height:1.5">The code works for 15 minutes.
				Do not share it with anyone.</p>
				<p style="margin:0;font-size:14px;line-height:1.5;color:#525252">%s</p>
				</td></tr>
				</table>
				</body>
				</html>
				""".formatted(title, instruction, code, ignoreNote);
		return new EmailContent(title, text, html);
	}

}
