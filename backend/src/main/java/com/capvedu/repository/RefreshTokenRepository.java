package com.capvedu.repository;

import java.time.Instant;

public interface RefreshTokenRepository {
    void save(long userId, String tokenHash, Instant expiresAt, String ipAddress, String userAgent);

    boolean isActive(String tokenHash, Instant now);

    void revoke(String tokenHash, Instant revokedAt);

    void revokeAllForUser(long userId, Instant revokedAt);
}
