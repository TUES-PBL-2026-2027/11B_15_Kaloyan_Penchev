package com.scout.personalization.internal.entity;

import java.time.Instant;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "company_follows")
public class CompanyFollow {

	@EmbeddedId
	private CompanyFollowId id;

	private Instant followedAt;

	protected CompanyFollow() {
	}

}
