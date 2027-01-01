package com.scout.auth.internal.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.scout.auth.event.CodePurpose;
import com.scout.auth.internal.entity.EmailCode;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface EmailCodeRepository extends Repository<EmailCode, UUID> {

	List<EmailCode> findByUserIdAndPurposeOrderByCreatedAtDesc(UUID userId, CodePurpose purpose);

	EmailCode save(EmailCode code);

	@Modifying
	@Query("delete from EmailCode code where code.userId = :userId and code.createdAt < :time")
	void deleteCreatedBefore(UUID userId, Instant time);

}
