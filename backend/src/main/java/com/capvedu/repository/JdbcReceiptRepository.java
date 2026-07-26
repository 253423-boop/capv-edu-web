package com.capvedu.repository;

import com.capvedu.dto.ReceiptResponse;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcReceiptRepository implements ReceiptRepository {
    private final DataSource dataSource;

    public JdbcReceiptRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public ReceiptResponse create(long compraId, String archivoRuta, String archivoNombre, String mimeType, long tamanoBytes) {
        String sql = """
                INSERT INTO COMPROBANTES_PAGO (compra_id, estudiante_id, storage_key, nombre_original, mime_type, tamano_bytes, estado)
                SELECT c.id, c.estudiante_id, ?, ?, ?, ?, 'en_revision'
                FROM COMPRAS c
                WHERE c.id = ?
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, archivoRuta);
            statement.setString(2, archivoNombre);
            statement.setString(3, mimeType);
            statement.setLong(4, tamanoBytes);
            statement.setLong(5, compraId);
            statement.executeUpdate();
            long id = generatedId(statement);
            return findById(id).orElseThrow();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible guardar el comprobante", exception);
        }
    }

    @Override
    public Optional<ReceiptResponse> findById(long id) {
        String sql = "SELECT cp.id, cp.compra_id, cp.nombre_original AS archivo_nombre, cp.mime_type, cp.tamano_bytes, cp.estado, cp.motivo_rechazo, cp.creado_en, u.nombre_completo AS estudiante_nombre FROM COMPROBANTES_PAGO cp JOIN ESTUDIANTES e ON e.id = cp.estudiante_id JOIN USUARIOS u ON u.id = e.usuario_id WHERE cp.id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar el comprobante", exception);
        }
    }

    @Override
    public Optional<String> findStorageKeyById(long id) {
        String sql = "SELECT storage_key FROM COMPROBANTES_PAGO WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(result.getString("storage_key")) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar el archivo del comprobante", exception);
        }
    }

    @Override
    public List<ReceiptResponse> listByCompra(long compraId) {
        String sql = "SELECT cp.id, cp.compra_id, cp.nombre_original AS archivo_nombre, cp.mime_type, cp.tamano_bytes, cp.estado, cp.motivo_rechazo, cp.creado_en, u.nombre_completo AS estudiante_nombre FROM COMPROBANTES_PAGO cp JOIN ESTUDIANTES e ON e.id = cp.estudiante_id JOIN USUARIOS u ON u.id = e.usuario_id WHERE cp.compra_id = ? ORDER BY cp.creado_en DESC";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, compraId);
            try (ResultSet result = statement.executeQuery()) {
                List<ReceiptResponse> list = new ArrayList<>();
                while (result.next()) {
                    list.add(map(result));
                }
                return list;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible listar comprobantes", exception);
        }
    }

    @Override
    public List<ReceiptResponse> listPending() {
        String sql = "SELECT cp.id, cp.compra_id, cp.nombre_original AS archivo_nombre, cp.mime_type, cp.tamano_bytes, cp.estado, cp.motivo_rechazo, cp.creado_en, u.nombre_completo AS estudiante_nombre FROM COMPROBANTES_PAGO cp JOIN ESTUDIANTES e ON e.id = cp.estudiante_id JOIN USUARIOS u ON u.id = e.usuario_id WHERE cp.estado = 'en_revision' ORDER BY cp.creado_en";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<ReceiptResponse> list = new ArrayList<>();
            while (result.next()) {
                list.add(map(result));
            }
            return list;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible listar comprobantes pendientes", exception);
        }
    }

    @Override
    public List<ReceiptResponse> listAll() {
        String sql = "SELECT cp.id, cp.compra_id, cp.nombre_original AS archivo_nombre, cp.mime_type, cp.tamano_bytes, cp.estado, cp.motivo_rechazo, cp.creado_en, u.nombre_completo AS estudiante_nombre FROM COMPROBANTES_PAGO cp JOIN ESTUDIANTES e ON e.id = cp.estudiante_id JOIN USUARIOS u ON u.id = e.usuario_id ORDER BY cp.creado_en DESC";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<ReceiptResponse> list = new ArrayList<>();
            while (result.next()) {
                list.add(map(result));
            }
            return list;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible listar comprobantes", exception);
        }
    }

    @Override
    public ReceiptResponse updateStatus(long id, String estado, String motivoRechazo) {
        String sql = "UPDATE COMPROBANTES_PAGO SET estado = ?, motivo_rechazo = ?, revisado_en = UTC_TIMESTAMP(6) WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, estado);
            statement.setString(2, motivoRechazo);
            statement.setLong(3, id);
            int updated = statement.executeUpdate();
            if (updated == 0) return null;
            return findById(id).orElse(null);
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar el estado del comprobante", exception);
        }
    }

    private ReceiptResponse map(ResultSet result) throws SQLException {
        Timestamp ts = result.getTimestamp("creado_en");
        return new ReceiptResponse(
                result.getLong("id"),
                result.getLong("compra_id"),
                result.getString("archivo_nombre"),
                result.getString("mime_type"),
                result.getLong("tamano_bytes"),
                toApiStatus(result.getString("estado")),
                result.getString("motivo_rechazo"),
                ts != null ? ts.toInstant() : Instant.now(),
                result.getString("estudiante_nombre")
        );
    }

    private long generatedId(PreparedStatement statement) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("No se obtuvo ID generado");
            }
            return keys.getLong(1);
        }
    }

    private String toApiStatus(String estado) {
        return "en_revision".equals(estado) ? "pendiente" : estado;
    }
}
