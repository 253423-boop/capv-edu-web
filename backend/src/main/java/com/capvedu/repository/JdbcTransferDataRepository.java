package com.capvedu.repository;

import com.capvedu.dto.TransferDataResponse;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public final class JdbcTransferDataRepository implements TransferDataRepository {
    private final DataSource dataSource;

    public JdbcTransferDataRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<TransferDataResponse> findActive() {
        String sql = "SELECT id, banco, beneficiario AS titular, numero_cuenta AS cuenta, clabe FROM DATOS_TRANSFERENCIA WHERE vigente = 1 AND eliminado_en IS NULL LIMIT 1";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? Optional.of(map(result)) : Optional.empty();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar datos de transferencia", exception);
        }
    }

    @Override
    public TransferDataResponse save(String banco, String titular, String cuenta, String clabe) {
        Optional<TransferDataResponse> active = findActive();
        if (active.isPresent()) {
            String sql = "UPDATE DATOS_TRANSFERENCIA SET banco = ?, beneficiario = ?, numero_cuenta = ?, clabe = ? WHERE id = ?";
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, banco.trim());
                statement.setString(2, titular.trim());
                statement.setString(3, cuenta.trim());
                statement.setString(4, clabe.trim());
                statement.setLong(5, active.get().id());
                statement.executeUpdate();
                return findActive().orElseThrow();
            } catch (SQLException exception) {
                throw new IllegalStateException("No fue posible actualizar datos de transferencia", exception);
            }
        } else {
            String sql = "INSERT INTO DATOS_TRANSFERENCIA (banco, beneficiario, numero_cuenta, clabe, vigente) VALUES (?, ?, ?, ?, 1)";
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, banco.trim());
                statement.setString(2, titular.trim());
                statement.setString(3, cuenta.trim());
                statement.setString(4, clabe.trim());
                statement.executeUpdate();
                return findActive().orElseThrow();
            } catch (SQLException exception) {
                throw new IllegalStateException("No fue posible guardar datos de transferencia", exception);
            }
        }
    }

    private TransferDataResponse map(ResultSet result) throws SQLException {
        return new TransferDataResponse(
                result.getLong("id"),
                result.getString("banco"),
                result.getString("titular"),
                result.getString("cuenta"),
                result.getString("clabe")
        );
    }
}
