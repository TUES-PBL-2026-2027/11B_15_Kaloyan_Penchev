package com.scout.auth.internal.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.scout.auth.api.DigestSubscriber;
import com.scout.auth.internal.entity.UserProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface UserProfileRepository extends Repository<UserProfile, UUID> {

	@EntityGraph(attributePaths = "user")
	Optional<UserProfile> findByUserId(UUID userId);

	UserProfile save(UserProfile profile);

	@Query("""
			select new com.scout.auth.api.DigestSubscriber(user.id, user.email)
			from UserProfile profile join profile.user user
			where profile.digestEnabled = true and user.emailVerifiedAt is not null
			order by user.createdAt, user.id""")
	List<DigestSubscriber> findDigestSubscribers();

	boolean existsByUserIdAndDigestEnabledTrue(UUID userId);

}
