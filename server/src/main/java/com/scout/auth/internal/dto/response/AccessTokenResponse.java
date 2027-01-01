package com.scout.auth.internal.dto.response;

public record AccessTokenResponse(String accessToken, long expiresInSeconds) {
}
