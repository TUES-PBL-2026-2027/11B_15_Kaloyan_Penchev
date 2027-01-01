package com.scout.auth.internal.service;

import java.nio.charset.StandardCharsets;

import com.scout.auth.internal.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class PasswordService {

	private static final int MAX_BYTES = 72;

	private final PasswordEncoder encoder;

	PasswordService(PasswordEncoder encoder) {
		this.encoder = encoder;
	}

	String hash(String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The password is too long");
		}
		return encoder.encode(password);
	}

	boolean matches(User user, String password) {
		if (user.isLocked()) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
					"Too many wrong passwords. Try again in 15 minutes");
		}
		if (!encoder.matches(password, user.getPasswordHash())) {
			user.recordFailedLogin();
			return false;
		}
		user.clearFailedLogins();
		return true;
	}

}
