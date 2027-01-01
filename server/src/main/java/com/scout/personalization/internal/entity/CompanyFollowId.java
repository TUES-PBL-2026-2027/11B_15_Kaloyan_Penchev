package com.scout.personalization.internal.entity;

import java.util.UUID;

import jakarta.persistence.Embeddable;

@Embeddable
public record CompanyFollowId(UUID userId, UUID companyId) {
}
