package com.scout.auth.internal.service;

import java.util.Locale;

final class Emails {

	private Emails() {
	}

	static String normalize(String email) {
		return email.toLowerCase(Locale.ROOT);
	}

}
