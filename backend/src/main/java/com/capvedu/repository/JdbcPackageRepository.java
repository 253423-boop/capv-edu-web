package com.capvedu.repository;

import com.capvedu.dto.PackageResponse;
import com.capvedu.dto.PurchaseResponse;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcPackageRepository implements PackageRepository {
    private final DataSource dataSource;

    public JdbcPackageRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<PackageResponse> listPackages(boolean soloActivos) {
        String sql = "SELECT id, nombre, descripcion, precio, sesiones_incluidas, duracion_sesion_minutos, activo FROM PAQUETES WHERE eliminado_en IS NULL"
                + (soloActivos ? " AND activo = 1" : "") + " ORDER BY nombre";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<PackageResponse> list = new ArrayList<>();
            while (result.next()) {
                list.add(mapPackage(result));
            }
            return list;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible listar paquetes", exception);
        }
    }

    @Override
    public Optional<PackageResponse> findPackageById(long id) {
        String sql = "SELECT id, nombre, descripcion, precio, sesiones_incluidas, duracion_sesion_minutos, activo FROM PAQUETES WHERE id = ? AND eliminado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapPackage(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar el paquete", exception);
        }
    }

    @Override
    public PackageResponse createPackage(String nombre, String descripcion, double precio, int sesiones, int duracionDias) {
        String sql = "INSERT INTO PAQUETES (nombre, descripcion, precio, sesiones_incluidas, duracion_sesion_minutos, activo) VALUES (?, ?, ?, ?, ?, 1)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, nombre.trim());
            statement.setString(2, clean(descripcion));
            statement.setDouble(3, precio);
            statement.setInt(4, sesiones);
            statement.setInt(5, duracionDias);
            statement.executeUpdate();
            long id = generatedId(statement);
            return findPackageById(id).orElseThrow();
        } catch (SQLIntegrityConstraintViolationException exception) {
            throw new DuplicateNameException(nombre);
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible crear el paquete", exception);
        }
    }

    @Override
    public PackageResponse updatePackage(long id, String nombre, String descripcion, Double precio, Integer sesiones, Integer duracionDias) {
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                if (nombre != null) {
                    try (PreparedStatement stmt = connection.prepareStatement(
                            "UPDATE PAQUETES SET nombre = ? WHERE id = ? AND eliminado_en IS NULL")) {
                        stmt.setString(1, nombre.trim());
                        stmt.setLong(2, id);
                        stmt.executeUpdate();
                    }
                }
                if (descripcion != null) {
                    try (PreparedStatement stmt = connection.prepareStatement(
                            "UPDATE PAQUETES SET descripcion = ? WHERE id = ? AND eliminado_en IS NULL")) {
                        stmt.setString(1, clean(descripcion));
                        stmt.setLong(2, id);
                        stmt.executeUpdate();
                    }
                }
                if (precio != null) {
                    try (PreparedStatement stmt = connection.prepareStatement(
                            "UPDATE PAQUETES SET precio = ? WHERE id = ? AND eliminado_en IS NULL")) {
                        stmt.setDouble(1, precio);
                        stmt.setLong(2, id);
                        stmt.executeUpdate();
                    }
                }
                if (sesiones != null) {
                    try (PreparedStatement stmt = connection.prepareStatement(
                            "UPDATE PAQUETES SET sesiones_incluidas = ? WHERE id = ? AND eliminado_en IS NULL")) {
                        stmt.setInt(1, sesiones);
                        stmt.setLong(2, id);
                        stmt.executeUpdate();
                    }
                }
                if (duracionDias != null) {
                    try (PreparedStatement stmt = connection.prepareStatement(
                            "UPDATE PAQUETES SET duracion_sesion_minutos = ? WHERE id = ? AND eliminado_en IS NULL")) {
                        stmt.setInt(1, duracionDias);
                        stmt.setLong(2, id);
                        stmt.executeUpdate();
                    }
                }
                connection.commit();
                connection.setAutoCommit(autoCommit);
                return findPackageById(id).orElse(null);
            } catch (SQLIntegrityConstraintViolationException exception) {
                connection.rollback();
                throw new DuplicateNameException(nombre);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (DuplicateNameException exception) {
            throw exception;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar el paquete", exception);
        }
    }

    @Override
    public PackageResponse updatePackageStatus(long id, boolean activo) {
        String sql = "UPDATE PAQUETES SET activo = ? WHERE id = ? AND eliminado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, activo);
            statement.setLong(2, id);
            int updated = statement.executeUpdate();
            if (updated == 0) return null;
            return findPackageById(id).orElse(null);
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar el estado del paquete", exception);
        }
    }

    @Override
    public boolean deletePackage(long id) {
        String sql = "UPDATE PAQUETES SET activo = 0, eliminado_en = UTC_TIMESTAMP(6) WHERE id = ? AND eliminado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible eliminar el paquete", exception);
        }
    }

    @Override
    public PurchaseResponse createPurchase(long estudianteId, long paqueteId, double precioSnapshot, int sesionesSnapshot) {
        String sql = """
                INSERT INTO COMPRAS (
                    estudiante_id, paquete_id, paquete_nombre_snapshot,
                    sesiones_contratadas, duracion_sesion_minutos_snapshot,
                    precio_snapshot, estado
                )
                SELECT ?, p.id, p.nombre, ?, p.duracion_sesion_minutos, ?, 'pendiente_comprobante'
                FROM PAQUETES p
                WHERE p.id = ? AND p.activo = 1 AND p.eliminado_en IS NULL
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, resolveEstudianteId(connection, estudianteId));
            statement.setInt(2, sesionesSnapshot);
            statement.setDouble(3, precioSnapshot);
            statement.setLong(4, paqueteId);
            statement.executeUpdate();
            long id = generatedId(statement);
            return findPurchaseById(id).orElseThrow();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible crear la compra", exception);
        }
    }

    @Override
    public List<PurchaseResponse> listPurchasesByStudent(long estudianteId) {
        String sql = """
                SELECT c.id, c.estudiante_id, c.paquete_id, c.paquete_nombre_snapshot AS paquete_nombre,
                       c.precio_snapshot, c.sesiones_contratadas AS sesiones_snapshot, c.estado, c.creado_en
                FROM COMPRAS c
                WHERE c.estudiante_id = ?
                ORDER BY c.creado_en DESC
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, resolveEstudianteId(connection, estudianteId));
            try (ResultSet result = statement.executeQuery()) {
                List<PurchaseResponse> list = new ArrayList<>();
                while (result.next()) {
                    list.add(mapPurchase(result));
                }
                return list;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible listar compras del estudiante", exception);
        }
    }

    @Override
    public Optional<PurchaseResponse> findPurchaseById(long id) {
        String sql = """
                SELECT c.id, c.estudiante_id, c.paquete_id, c.paquete_nombre_snapshot AS paquete_nombre,
                       c.precio_snapshot, c.sesiones_contratadas AS sesiones_snapshot, c.estado, c.creado_en
                FROM COMPRAS c
                WHERE c.id = ?
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapPurchase(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar la compra", exception);
        }
    }

    @Override
    public Optional<PurchaseResponse> findCurrentPurchaseByStudent(long estudianteId) {
        String sql = """
                SELECT c.id, c.estudiante_id, c.paquete_id, c.paquete_nombre_snapshot AS paquete_nombre,
                       c.precio_snapshot, c.sesiones_contratadas AS sesiones_snapshot, c.estado, c.creado_en
                FROM COMPRAS c
                WHERE c.estudiante_id = ? AND c.estado IN ('pendiente_comprobante', 'en_revision', 'aprobada')
                ORDER BY c.creado_en DESC
                LIMIT 1
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, resolveEstudianteId(connection, estudianteId));
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapPurchase(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar la compra actual", exception);
        }
    }

    @Override
    public Optional<PurchaseResponse> findLatestPurchaseByStudent(long estudianteId) {
        String sql = """
                SELECT c.id, c.estudiante_id, c.paquete_id, c.paquete_nombre_snapshot AS paquete_nombre,
                       c.precio_snapshot, c.sesiones_contratadas AS sesiones_snapshot, c.estado, c.creado_en
                FROM COMPRAS c
                WHERE c.estudiante_id = ?
                ORDER BY c.creado_en DESC, c.id DESC
                LIMIT 1
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, resolveEstudianteId(connection, estudianteId));
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapPurchase(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar la compra más reciente", exception);
        }
    }

    @Override
    public PurchaseResponse updatePurchaseStatus(long id, String estado) {
        String sql = "UPDATE COMPRAS SET estado = ?, activada_en = CASE WHEN ? = 'aprobada' THEN UTC_TIMESTAMP(6) ELSE activada_en END, rechazada_en = CASE WHEN ? = 'rechazada' THEN UTC_TIMESTAMP(6) ELSE rechazada_en END WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            String dbEstado = toDbPurchaseStatus(estado);
            statement.setString(1, dbEstado);
            statement.setString(2, dbEstado);
            statement.setString(3, dbEstado);
            statement.setLong(4, id);
            int updated = statement.executeUpdate();
            if (updated == 0) return null;
            return findPurchaseById(id).orElse(null);
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar el estado de la compra", exception);
        }
    }

    @Override
    public int getStudentSessionBalance(long estudianteId) {
        String sql = """
                SELECT COALESCE(SUM(sesiones_disponibles), 0)
                FROM SALDOS_SESION
                WHERE estudiante_id = ? AND estado = 'activo'
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, resolveEstudianteId(connection, estudianteId));
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar el saldo de sesiones", exception);
        }
    }

    @Override
    public int getAvailableSessionsForPurchase(long compraId) {
        String sql = "SELECT COALESCE(sesiones_disponibles, 0) FROM SALDOS_SESION WHERE compra_id = ?";
        String repairSql = """
                INSERT IGNORE INTO SALDOS_SESION (compra_id, estudiante_id, sesiones_asignadas, sesiones_consumidas, estado)
                SELECT id, estudiante_id, sesiones_contratadas, 0, 'activo'
                FROM COMPRAS
                WHERE id = ? AND estado = 'aprobada'
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement repair = connection.prepareStatement(repairSql);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            // Repairs approved purchases created before balances were linked by purchase.
            repair.setLong(1, compraId);
            repair.executeUpdate();
            statement.setLong(1, compraId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar las sesiones de la compra", exception);
        }
    }

    @Override
    public void setStudentSessionBalance(long estudianteId, int saldo) {
        String sql = """
                INSERT INTO SALDOS_SESION (compra_id, estudiante_id, sesiones_asignadas, sesiones_consumidas, estado)
                VALUES (COALESCE((SELECT id FROM COMPRAS WHERE estudiante_id = ? ORDER BY creado_en DESC LIMIT 1), 0), ?, ?, 0, 'activo')
                ON DUPLICATE KEY UPDATE sesiones_asignadas = VALUES(sesiones_asignadas), sesiones_consumidas = 0, estado = 'activo'
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            long dbEstudianteId = resolveEstudianteId(connection, estudianteId);
            statement.setLong(1, dbEstudianteId);
            statement.setLong(2, dbEstudianteId);
            statement.setInt(3, Math.max(0, saldo));
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar el saldo de sesiones", exception);
        }
    }

    @Override
    public void addStudentSessionBalance(long estudianteId, int sesiones) {
        int current = getStudentSessionBalance(estudianteId);
        setStudentSessionBalance(estudianteId, current + sesiones);
    }

    @Override
    public void setPurchaseSessionBalance(long compraId, long estudianteId, int saldo) {
        String sql = """
                INSERT INTO SALDOS_SESION (compra_id, estudiante_id, sesiones_asignadas, sesiones_consumidas, estado)
                VALUES (?, ?, ?, 0, 'activo')
                ON DUPLICATE KEY UPDATE sesiones_asignadas = VALUES(sesiones_asignadas), sesiones_consumidas = 0, estado = 'activo'
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, compraId);
            statement.setLong(2, resolveEstudianteId(connection, estudianteId));
            statement.setInt(3, Math.max(1, saldo));
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar el saldo de la compra", exception);
        }
    }

    private PackageResponse mapPackage(ResultSet result) throws SQLException {
        return new PackageResponse(
                result.getLong("id"),
                result.getString("nombre"),
                result.getString("descripcion"),
                result.getDouble("precio"),
                result.getInt("sesiones_incluidas"),
                result.getInt("duracion_sesion_minutos"),
                result.getBoolean("activo")
        );
    }

    private PurchaseResponse mapPurchase(ResultSet result) throws SQLException {
        Timestamp ts = result.getTimestamp("creado_en");
        return new PurchaseResponse(
                result.getLong("id"),
                result.getLong("estudiante_id"),
                result.getLong("paquete_id"),
                result.getString("paquete_nombre"),
                result.getDouble("precio_snapshot"),
                result.getInt("sesiones_snapshot"),
                toApiPurchaseStatus(result.getString("estado")),
                ts != null ? ts.toInstant() : Instant.now()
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

    private long resolveEstudianteId(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM ESTUDIANTES WHERE usuario_id = ? AND eliminado_en IS NULL")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getLong(1);
                }
            }
        }
        return id;
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? "Sin descripcion" : value.trim();
    }

    private String toDbPurchaseStatus(String estado) {
        return switch (estado) {
            case "pendiente" -> "pendiente_comprobante";
            case "activa" -> "aprobada";
            default -> estado;
        };
    }

    private String toApiPurchaseStatus(String estado) {
        return switch (estado) {
            case "pendiente_comprobante", "en_revision" -> "pendiente";
            case "aprobada" -> "activa";
            default -> estado;
        };
    }
}
