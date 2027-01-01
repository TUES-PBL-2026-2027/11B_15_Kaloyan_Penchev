package com.scout.auth.api.event;

import java.util.UUID;

public record CodeCreated(UUID userId, String email, String firstName, CodePurpose purpose, String code) {
}
