package com.scout.auth.internal.service;

public record SignedIn(String accessToken, String refreshToken) {
}
