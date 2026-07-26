package com.capvedu.repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;

public final class JdbcPasswordResetTokenRepository implements PasswordResetTokenRepository {
    private final DataSource dataSource;

    public JdbcPasswordResetTokenRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void save(long userId, String tokenHash, Instant expiresAt) {
        String sql = "INSERT INTO PASSWORD_RESET_TOKENS (usuario_id, token_hash, expira_en) VALUES (?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, tokenHash);
            statement.setTimestamp(3, Timestamp.from(expiresAt));
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible guardar el token de recuperación", exception);
        }
    }
}
