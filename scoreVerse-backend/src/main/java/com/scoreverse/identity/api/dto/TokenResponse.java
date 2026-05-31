package com.scoreverse.identity.api.dto;

public record TokenResponse(
        String accessToken,
        long expiresIn,
        String refreshToken,
        String tokenType
) {
    public static TokenResponse from(com.scoreverse.identity.application.AuthService.TokenPair pair) {
        return new TokenResponse(pair.accessToken(), pair.expiresIn(), pair.refreshToken(), "Bearer");
    }
}
