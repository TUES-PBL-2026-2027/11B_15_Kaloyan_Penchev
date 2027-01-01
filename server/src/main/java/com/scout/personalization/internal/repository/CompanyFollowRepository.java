package com.scout.personalization.internal.repository;

import java.util.List;
import java.util.UUID;

import com.scout.personalization.internal.entity.CompanyFollow;
import com.scout.personalization.internal.entity.CompanyFollowId;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface CompanyFollowRepository extends Repository<CompanyFollow, CompanyFollowId> {

	@Query("""
			select follow.id.companyId from CompanyFollow follow
			where follow.id.userId = :userId
			order by follow.followedAt desc, follow.id.companyId""")
	List<UUID> findCompanyIds(UUID userId);

	@Modifying
	@Query(nativeQuery = true, value = """
			INSERT INTO company_follows (user_id, company_id) VALUES (:userId, :companyId)
			ON CONFLICT DO NOTHING""")
	void add(UUID userId, UUID companyId);

	@Modifying
	@Query("delete from CompanyFollow follow where follow.id.userId = :userId and follow.id.companyId = :companyId")
	void remove(UUID userId, UUID companyId);

}
