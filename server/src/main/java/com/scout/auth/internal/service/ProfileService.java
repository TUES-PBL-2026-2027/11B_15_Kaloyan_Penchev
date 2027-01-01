package com.scout.auth.internal.service;

import java.util.List;
import java.util.UUID;

import com.scout.auth.api.AuthApi;
import com.scout.auth.api.DigestSubscriber;
import com.scout.auth.internal.dto.request.UpdateProfileRequest;
import com.scout.auth.internal.dto.response.ProfileResponse;
import com.scout.auth.internal.entity.UserProfile;
import com.scout.auth.internal.repository.UserProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ProfileService implements AuthApi {

	private final UserProfileRepository profiles;

	ProfileService(UserProfileRepository profiles) {
		this.profiles = profiles;
	}

	@Transactional(readOnly = true)
	public ProfileResponse getProfile(UUID userId) {
		return ProfileResponse.of(find(userId));
	}

	public ProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
		UserProfile profile = find(userId);
		if (request.firstName() != null) {
			profile.setFirstName(requireText(request.firstName()));
		}
		if (request.lastName() != null) {
			profile.setLastName(requireText(request.lastName()));
		}
		if (request.digestEnabled() != null) {
			profile.setDigestEnabled(request.digestEnabled());
		}
		return ProfileResponse.of(profile);
	}

	@Override
	@Transactional(readOnly = true)
	public List<DigestSubscriber> findDigestSubscribers() {
		return profiles.findDigestSubscribers();
	}

	@Override
	@Transactional(readOnly = true)
	public boolean wantsDigest(UUID userId) {
		return profiles.existsByUserIdAndDigestEnabledTrue(userId);
	}

	static ResponseStatusException signedOut() {
		return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "You need to sign in");
	}

	private UserProfile find(UUID userId) {
		return profiles.findByUserId(userId).orElseThrow(ProfileService::signedOut);
	}

	private static String requireText(String name) {
		if (name.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Names must not be blank");
		}
		return name.strip();
	}

}
