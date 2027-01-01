package com.scout.auth.api;

import java.util.UUID;

public record DigestSubscriber(UUID userId, String email) {
}
