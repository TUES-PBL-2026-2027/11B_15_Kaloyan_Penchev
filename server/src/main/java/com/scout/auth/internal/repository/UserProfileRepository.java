package com.scout.auth.internal.repository;

import java.util.Optional;
import java.util.UUID;

import com.scout.auth.internal.entity.UserProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

public interface UserProfileRepository extends Repository<UserProfile, UUID> {

	@EntityGraph(attributePaths = "user")
	Optional<UserProfile> findByUserId(UUID userId);

	UserProfile save(UserProfile profile);

}
