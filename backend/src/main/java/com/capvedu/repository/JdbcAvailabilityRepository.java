package com.capvedu.repository;

import com.capvedu.dto.AvailabilityResponse;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcAvailabilityRepository implements AvailabilityRepository {
    private final HikariDataSource dataSource;
    @SuppressWarnings("unused")
    private final UserRepository userRepository;

    public JdbcAvailabilityRepository(HikariDataSource dataSource, UserRepository userRepository) {
        this.dataSource = dataSource;
        this.userRepository = userRepository;
    }

    @Override
    public AvailabilityResponse create(long docenteId, Instant fechaInicio, Instant fechaFin) {
        String sql = """
                INSERT INTO DISPONIBILIDADES_DOCENTE (docente_materia_nivel_id, inicio_utc, fin_utc, creado_por_usuario_id)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            long realDocenteId = resolveDocenteId(conn, docenteId);
            stmt.setLong(1, firstAssignmentId(conn, realDocenteId));
            stmt.setTimestamp(2, Timestamp.from(fechaInicio));
            stmt.setTimestamp(3, Timestamp.from(fechaFin));
            stmt.setLong(4, userIdForDocente(conn, realDocenteId));
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getLong(1)).orElseThrow();
                }
            }
            throw new IllegalStateException("No se pudo crear la disponibilidad");
        } catch (SQLException exception) {
            throw new RuntimeException("Error al crear disponibilidad", exception);
        }
    }

    @Override
    public Optional<AvailabilityResponse> findById(long id) {
        String sql = baseSelect() + " WHERE d.id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && rs.getObject("eliminado_en") == null) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException exception) {
            throw new RuntimeException("Error al buscar disponibilidad", exception);
        }
    }

    @Override
    public List<AvailabilityResponse> findByDocente(long docenteId) {
        String sql = baseSelect() + " WHERE dmn.docente_id = ? AND d.eliminado_en IS NULL ORDER BY d.inicio_utc";
        try (Connection conn = dataSource.getConnection()) {
            return listQuery(sql, resolveDocenteId(conn, docenteId));
        } catch (SQLException exception) {
            throw new RuntimeException("Error al listar disponibilidades", exception);
        }
    }

    @Override
    public List<AvailabilityResponse> search(Long nivelId, Long materiaId, Long docenteId, Instant desde, Instant hasta) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT d.id, doc.usuario_id AS docente_id, u.nombre_completo AS docente_nombre, d.inicio_utc, d.fin_utc, d.estado, d.eliminado_en
                FROM DISPONIBILIDADES_DOCENTE d
                JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.id = d.docente_materia_nivel_id
                JOIN MATERIA_NIVEL mn ON mn.id = dmn.materia_nivel_id
                JOIN DOCENTES doc ON doc.id = dmn.docente_id
                JOIN USUARIOS u ON u.id = doc.usuario_id
                WHERE d.eliminado_en IS NULL
                  AND d.estado = 'disponible'
                """);
        if (docenteId != null) {
            sql.append("AND dmn.docente_id = ? ");
            try (Connection conn = dataSource.getConnection()) {
                params.add(resolveDocenteId(conn, docenteId));
            } catch (SQLException exception) {
                throw new RuntimeException("Error al resolver docente", exception);
            }
        }
        if (materiaId != null) {
            sql.append("AND mn.materia_id = ? ");
            params.add(materiaId);
        }
        if (nivelId != null) {
            sql.append("AND mn.nivel_academico_id = ? ");
            params.add(nivelId);
        }
        if (desde != null) {
            sql.append("AND d.fin_utc >= ? ");
            params.add(Timestamp.from(desde));
        }
        if (hasta != null) {
            sql.append("AND d.inicio_utc <= ? ");
            params.add(Timestamp.from(hasta));
        }
        sql.append("ORDER BY d.inicio_utc");
        return listQuery(sql.toString(), params.toArray());
    }

    @Override
    public boolean delete(long id) {
        String sql = "UPDATE DISPONIBILIDADES_DOCENTE SET eliminado_en = ?, estado = 'cancelada' WHERE id = ? AND eliminado_en IS NULL";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.from(Instant.now()));
            stmt.setLong(2, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new RuntimeException("Error al eliminar disponibilidad", exception);
        }
    }

    @Override
    public boolean existsOverlap(long docenteId, Instant fechaInicio, Instant fechaFin, Long excludeId) {
        String sql = """
                SELECT COUNT(*)
                FROM DISPONIBILIDADES_DOCENTE d
                JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.id = d.docente_materia_nivel_id
                WHERE dmn.docente_id = ? AND d.eliminado_en IS NULL
                  AND d.estado IN ('disponible', 'reservada')
                  AND d.inicio_utc < ? AND ? < d.fin_utc
                """;
        if (excludeId != null) {
            sql += " AND d.id != ?";
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, resolveDocenteId(conn, docenteId));
            stmt.setTimestamp(2, Timestamp.from(fechaFin));
            stmt.setTimestamp(3, Timestamp.from(fechaInicio));
            if (excludeId != null) {
                stmt.setLong(4, excludeId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException exception) {
            throw new RuntimeException("Error al verificar traslape", exception);
        }
    }

    @Override
    public boolean docenteHasSubjectAtLevel(long docenteId, long nivelId, long materiaId) {
        String sql = """
                SELECT COUNT(*)
                FROM DOCENTE_MATERIA_NIVEL dmn
                JOIN MATERIA_NIVEL mn ON mn.id = dmn.materia_nivel_id
                WHERE dmn.docente_id = ? AND mn.nivel_academico_id = ? AND mn.materia_id = ?
                  AND dmn.activo = 1 AND mn.activo = 1
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, resolveDocenteId(conn, docenteId));
            stmt.setLong(2, nivelId);
            stmt.setLong(3, materiaId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException exception) {
            throw new RuntimeException("Error al verificar competencia docente", exception);
        }
    }

    private List<AvailabilityResponse> listQuery(String sql, Object... params) {
        List<AvailabilityResponse> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                if (params[i] instanceof Timestamp ts) {
                    stmt.setTimestamp(i + 1, ts);
                } else if (params[i] instanceof Long l) {
                    stmt.setLong(i + 1, l);
                } else {
                    stmt.setObject(i + 1, params[i]);
                }
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    if (rs.getObject("eliminado_en") == null) {
                        results.add(mapRow(rs));
                    }
                }
            }
            return results;
        } catch (SQLException exception) {
            throw new RuntimeException("Error al listar disponibilidades", exception);
        }
    }

    private AvailabilityResponse mapRow(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long docenteId = rs.getLong("docente_id");
        Instant fechaInicio = rs.getTimestamp("inicio_utc").toInstant();
        Instant fechaFin = rs.getTimestamp("fin_utc").toInstant();
        String docenteNombre = rs.getString("docente_nombre");
        boolean libre = "disponible".equals(rs.getString("estado"));
        return new AvailabilityResponse(id, docenteId, docenteNombre, fechaInicio, fechaFin, libre);
    }

    private String baseSelect() {
        return """
                SELECT d.id, doc.usuario_id AS docente_id, u.nombre_completo AS docente_nombre, d.inicio_utc, d.fin_utc, d.estado, d.eliminado_en
                FROM DISPONIBILIDADES_DOCENTE d
                JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.id = d.docente_materia_nivel_id
                JOIN DOCENTES doc ON doc.id = dmn.docente_id
                JOIN USUARIOS u ON u.id = doc.usuario_id
                """;
    }

    private long resolveDocenteId(Connection conn, long id) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT id FROM DOCENTES WHERE usuario_id = ? AND eliminado_en IS NULL")) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        return id;
    }

    private long userIdForDocente(Connection conn, long docenteId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT usuario_id FROM DOCENTES WHERE id = ? AND eliminado_en IS NULL")) {
            stmt.setLong(1, docenteId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new IllegalArgumentException("DOCENTE_NO_ENCONTRADO");
    }

    private long firstAssignmentId(Connection conn, long docenteId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT id FROM DOCENTE_MATERIA_NIVEL WHERE docente_id = ? AND activo = 1 ORDER BY id LIMIT 1")) {
            stmt.setLong(1, docenteId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new IllegalArgumentException("DOCENTE_SIN_ASIGNACIONES");
    }
}
