package com.scout.auth.event;

import java.util.UUID;

public record CodeCreated(UUID userId, String email, CodePurpose purpose, String code) {
}
