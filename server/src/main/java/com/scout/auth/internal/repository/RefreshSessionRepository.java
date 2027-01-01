package com.scout.auth.internal.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.scout.auth.internal.entity.RefreshSession;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface RefreshSessionRepository extends Repository<RefreshSession, UUID> {

	Optional<RefreshSession> findByTokenHash(String tokenHash);

	RefreshSession save(RefreshSession session);

	@Modifying
	@Query("update RefreshSession session set session.revokedAt = :time where session.userId = :userId and session.revokedAt is null")
	void revokeAll(UUID userId, Instant time);

	@Modifying
	@Query("delete from RefreshSession session where session.userId = :userId and (session.expiresAt < :time or session.revokedAt is not null)")
	void deleteInactive(UUID userId, Instant time);

}
