package com.scout.auth.internal.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.scout.auth.api.event.CodePurpose;
import com.scout.auth.internal.entity.AuthToken;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface AuthTokenRepository extends Repository<AuthToken, UUID> {

	List<AuthToken> findByUserIdAndPurposeOrderByCreatedAtDesc(UUID userId, CodePurpose purpose);

	AuthToken save(AuthToken token);

	@Modifying
	@Query("delete from AuthToken token where token.userId = :userId and token.createdAt < :time")
	void deleteCreatedBefore(UUID userId, Instant time);

}
