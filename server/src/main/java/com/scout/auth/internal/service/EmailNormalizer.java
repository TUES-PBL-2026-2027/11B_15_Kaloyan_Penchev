package com.scout.auth.internal.service;

import java.util.Locale;

final class EmailNormalizer {

	private EmailNormalizer() {
	}

	static String normalize(String email) {
		return email.toLowerCase(Locale.ROOT);
	}

}
