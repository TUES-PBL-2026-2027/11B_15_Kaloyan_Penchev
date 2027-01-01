package com.scout.auth.internal.dto.response;

import com.scout.auth.internal.entity.UserProfile;

public record ProfileResponse(String email, String firstName, String lastName, boolean digestEnabled) {

	public static ProfileResponse of(UserProfile profile) {
		return new ProfileResponse(profile.getUser().getEmail(), profile.getFirstName(), profile.getLastName(),
				profile.isDigestEnabled());
	}

}
