package com.scout.auth.internal.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import com.scout.auth.api.event.CodeCreated;
import com.scout.auth.api.event.CodePurpose;
import com.scout.auth.internal.entity.AuthToken;
import com.scout.auth.internal.entity.User;
import com.scout.auth.internal.entity.UserProfile;
import com.scout.auth.internal.repository.AuthTokenRepository;
import com.scout.auth.internal.repository.UserProfileRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class CodeService {

	private static final Duration MIN_INTERVAL = Duration.ofMinutes(1);

	private static final int MAX_PER_DAY = 10;

	private final SecureRandom random = new SecureRandom();

	private final AuthTokenRepository tokens;

	private final UserProfileRepository profiles;

	private final PasswordEncoder encoder;

	private final ApplicationEventPublisher events;

	CodeService(AuthTokenRepository tokens, UserProfileRepository profiles, PasswordEncoder encoder,
			ApplicationEventPublisher events) {
		this.tokens = tokens;
		this.profiles = profiles;
		this.encoder = encoder;
		this.events = events;
	}

	boolean send(User user, CodePurpose purpose) {
		Instant now = Instant.now();
		tokens.deleteCreatedBefore(user.getId(), now.minus(Duration.ofDays(1)));
		List<AuthToken> today = tokens.findByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose);
		if (today.size() >= MAX_PER_DAY
				|| !today.isEmpty() && today.getFirst().getCreatedAt().isAfter(now.minus(MIN_INTERVAL))) {
			return false;
		}
		String code = "%06d".formatted(random.nextInt(1_000_000));
		tokens.save(new AuthToken(user.getId(), purpose, encoder.encode(code)));
		UserProfile profile = profiles.findByUserId(user.getId()).orElseThrow();
		events.publishEvent(new CodeCreated(user.getId(), user.getEmail(), profile.getFirstName(), purpose, code));
		return true;
	}

	boolean use(User user, CodePurpose purpose, String code) {
		List<AuthToken> today = tokens.findByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose);
		if (today.isEmpty() || !today.getFirst().isUsable()) {
			return false;
		}
		AuthToken latest = today.getFirst();
		if (!encoder.matches(code, latest.getTokenDigest())) {
			latest.recordFailedAttempt();
			return false;
		}
		latest.consume();
		return true;
	}

}
