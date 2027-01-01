package com.scout.personalization.event;

import java.util.List;
import java.util.UUID;

import com.scout.company.api.CompanySummaryResponse;

public record DigestCreated(UUID userId, String email, List<CompanySummaryResponse> bestMatches, int moreMatches) {
}
