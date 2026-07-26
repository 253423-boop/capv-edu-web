package com.capvedu.dto;

import com.capvedu.model.UserPrincipal;

public record TokenResponse(
        String tokenType,
        String accessToken,
        long expiresInSeconds,
        String refreshToken,
        UserPrincipal usuario
) {}
