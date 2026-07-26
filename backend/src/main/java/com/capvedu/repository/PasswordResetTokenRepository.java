package com.capvedu.repository;

import java.time.Instant;

public interface PasswordResetTokenRepository {
    void save(long userId, String tokenHash, Instant expiresAt);
}
