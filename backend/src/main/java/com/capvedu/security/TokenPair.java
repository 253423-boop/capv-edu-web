package com.capvedu.security;

public record TokenPair(
        String accessToken,
        long accessExpiresInSeconds,
        String refreshToken
) {}
