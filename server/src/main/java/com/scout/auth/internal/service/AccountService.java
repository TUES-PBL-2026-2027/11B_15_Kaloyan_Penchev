package com.scout.auth.internal.service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.scout.auth.event.AccountDeleted;
import com.scout.auth.event.CodePurpose;
import com.scout.auth.internal.dto.request.RegisterRequest;
import com.scout.auth.internal.dto.request.ResetPasswordRequest;
import com.scout.auth.internal.dto.request.VerifyRequest;
import com.scout.auth.internal.entity.User;
import com.scout.auth.internal.entity.UserProfile;
import com.scout.auth.internal.repository.RefreshSessionRepository;
import com.scout.auth.internal.repository.UserProfileRepository;
import com.scout.auth.internal.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(noRollbackFor = ResponseStatusException.class)
public class AccountService {

	private final UserRepository users;

	private final UserProfileRepository profiles;

	private final RefreshSessionRepository sessions;

	private final PasswordService passwords;

	private final CodeService codes;

	private final ApplicationEventPublisher events;

	AccountService(UserRepository users, UserProfileRepository profiles, RefreshSessionRepository sessions,
			PasswordService passwords, CodeService codes, ApplicationEventPublisher events) {
		this.users = users;
		this.profiles = profiles;
		this.sessions = sessions;
		this.passwords = passwords;
		this.codes = codes;
		this.events = events;
	}

	@Transactional
	public void register(RegisterRequest request) {
		String email = EmailNormalizer.normalize(request.email());
		String passwordHash = passwords.hash(request.password());
		Optional<User> existing = users.findByEmail(email);
		User user;
		if (existing.isEmpty()) {
			user = users.save(new User(email, passwordHash));
			profiles.save(new UserProfile(user, request.firstName().strip(), request.lastName().strip()));
		}
		else {
			user = existing.get();
			if (user.isVerified()) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "This email is already registered");
			}
			user.changePassword(passwordHash);
			UserProfile profile = profiles.findByUserId(user.getId()).orElseThrow();
			profile.setFirstName(request.firstName().strip());
			profile.setLastName(request.lastName().strip());
		}
		if (!codes.send(user, CodePurpose.EMAIL_VERIFICATION)) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
					"A code was sent recently. Wait before signing up again");
		}
	}

	public void verify(VerifyRequest request) {
		User user = users.findByEmail(EmailNormalizer.normalize(request.email()))
				.filter(found -> !found.isVerified())
				.orElseThrow(AccountService::wrongCode);
		if (!passwords.matches(user, request.password())
				|| !codes.use(user, CodePurpose.EMAIL_VERIFICATION, request.code())) {
			throw wrongCode();
		}
		user.verify();
	}

	public void resendCode(String email) {
		users.findByEmail(EmailNormalizer.normalize(email))
				.filter(user -> !user.isVerified())
				.ifPresent(user -> codes.send(user, CodePurpose.EMAIL_VERIFICATION));
	}

	public void forgotPassword(String email) {
		users.findByEmail(EmailNormalizer.normalize(email))
				.filter(User::isVerified)
				.ifPresent(user -> codes.send(user, CodePurpose.PASSWORD_RESET));
	}

	public void resetPassword(ResetPasswordRequest request) {
		String passwordHash = passwords.hash(request.newPassword());
		User user = users.findByEmail(EmailNormalizer.normalize(request.email()))
				.filter(User::isVerified)
				.orElseThrow(AccountService::wrongResetCode);
		if (!codes.use(user, CodePurpose.PASSWORD_RESET, request.code())) {
			throw wrongResetCode();
		}
		user.changePassword(passwordHash);
		sessions.revokeAll(user.getId(), Instant.now());
	}

	public void delete(UUID userId, String password) {
		User user = users.findById(userId).orElseThrow(ProfileService::signedOut);
		if (!passwords.matches(user, password)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Wrong password");
		}
		users.delete(user);
		events.publishEvent(new AccountDeleted(user.getEmail()));
	}

	private static ResponseStatusException wrongCode() {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Wrong password, or a wrong or expired code");
	}

	private static ResponseStatusException wrongResetCode() {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Wrong or expired code");
	}

}
