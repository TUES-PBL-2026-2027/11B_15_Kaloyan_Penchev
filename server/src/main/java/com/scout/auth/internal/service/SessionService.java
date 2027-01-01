package com.scout.auth.internal.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import com.scout.auth.internal.entity.RefreshSession;
import com.scout.auth.internal.entity.User;
import com.scout.auth.internal.repository.RefreshSessionRepository;
import com.scout.auth.internal.repository.UserRepository;
import com.scout.auth.internal.security.AccessTokens;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(noRollbackFor = ResponseStatusException.class)
public class SessionService {

	private final SecureRandom random = new SecureRandom();

	private final UserRepository users;

	private final RefreshSessionRepository sessions;

	private final PasswordService passwords;

	private final AccessTokens accessTokens;

	SessionService(UserRepository users, RefreshSessionRepository sessions, PasswordService passwords,
			AccessTokens accessTokens) {
		this.users = users;
		this.sessions = sessions;
		this.passwords = passwords;
		this.accessTokens = accessTokens;
	}

	public SessionTokens login(String email, String password) {
		User user = users.findByEmail(EmailNormalizer.normalize(email)).orElseThrow(SessionService::wrongLogin);
		if (!passwords.matches(user, password)) {
			throw wrongLogin();
		}
		if (!user.isVerified()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Verify your email address first");
		}
		sessions.deleteInactive(user.getId(), Instant.now());
		String refreshToken = createRefreshToken();
		sessions.save(new RefreshSession(user.getId(), hash(refreshToken)));
		return new SessionTokens(accessTokens.create(user.getId()), refreshToken);
	}

	public String refresh(String refreshToken) {
		String tokenHash = hash(refreshToken);
		if (sessions.useActive(tokenHash, Instant.now()) == 0) {
			throw ProfileService.signedOut();
		}
		RefreshSession session = sessions.findByTokenHash(tokenHash).orElseThrow(ProfileService::signedOut);
		return accessTokens.create(session.getUserId());
	}

	public void logout(String refreshToken) {
		sessions.revoke(hash(refreshToken), Instant.now());
	}

	private String createRefreshToken() {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private static String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException(exception);
		}
	}

	private static ResponseStatusException wrongLogin() {
		return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password");
	}

}
