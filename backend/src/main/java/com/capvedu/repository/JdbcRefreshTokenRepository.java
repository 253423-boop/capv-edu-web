package com.capvedu.repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;

public final class JdbcRefreshTokenRepository implements RefreshTokenRepository {
    private final DataSource dataSource;

    public JdbcRefreshTokenRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void save(long userId, String tokenHash, Instant expiresAt, String ipAddress, String userAgent) {
        String sql = """
                INSERT INTO REFRESH_TOKENS (usuario_id, token_hash, expira_en, ip_creacion, user_agent)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, tokenHash);
            statement.setTimestamp(3, Timestamp.from(expiresAt));
            statement.setString(4, ipAddress);
            statement.setString(5, truncate(userAgent, 500));
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible guardar el refresh token", exception);
        }
    }

    @Override
    public boolean isActive(String tokenHash, Instant now) {
        String sql = """
                SELECT 1
                FROM REFRESH_TOKENS
                WHERE token_hash = ? AND revocado_en IS NULL AND expira_en > ?
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tokenHash);
            statement.setTimestamp(2, Timestamp.from(now));
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible validar el refresh token", exception);
        }
    }

    @Override
    public void revoke(String tokenHash, Instant revokedAt) {
        String sql = "UPDATE REFRESH_TOKENS SET revocado_en = ? WHERE token_hash = ? AND revocado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.from(revokedAt));
            statement.setString(2, tokenHash);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible revocar el refresh token", exception);
        }
    }

    @Override
    public void revokeAllForUser(long userId, Instant revokedAt) {
        String sql = "UPDATE REFRESH_TOKENS SET revocado_en = ? WHERE usuario_id = ? AND revocado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.from(revokedAt));
            statement.setLong(2, userId);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible revocar las sesiones del usuario", exception);
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
