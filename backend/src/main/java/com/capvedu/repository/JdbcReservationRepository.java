package com.capvedu.repository;

import com.capvedu.dto.ReservationResponse;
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

public final class JdbcReservationRepository implements ReservationRepository {
    private final HikariDataSource dataSource;
    private final AvailabilityRepository availabilityRepository;
    private final UserRepository userRepository;

    public JdbcReservationRepository(HikariDataSource dataSource, AvailabilityRepository availabilityRepository, UserRepository userRepository) {
        this.dataSource = dataSource;
        this.availabilityRepository = availabilityRepository;
        this.userRepository = userRepository;
    }

    @Override
    public ReservationResponse create(long disponibilidadId, long estudianteId, long paqueteId, String paqueteNombre) {
        String availabilitySql = """
                SELECT d.docente_materia_nivel_id, d.inicio_utc, d.fin_utc
                FROM DISPONIBILIDADES_DOCENTE d
                WHERE d.id = ? AND d.eliminado_en IS NULL AND d.estado = 'disponible'
                FOR UPDATE
                """;
        String insertSql = """
                INSERT INTO CLASES (
                    estudiante_id, saldo_sesion_id, disponibilidad_docente_id, docente_materia_nivel_id,
                    inicio_programado_utc, fin_programado_utc, estado
                ) VALUES (?, ?, ?, ?, ?, ?, 'solicitada')
                """;
        try (Connection conn = dataSource.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                long docenteMateriaNivelId;
                Timestamp inicio;
                Timestamp fin;
                try (PreparedStatement availability = conn.prepareStatement(availabilitySql)) {
                    availability.setLong(1, disponibilidadId);
                    try (ResultSet rs = availability.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("DISPONIBILIDAD_NO_ENCONTRADA");
                        docenteMateriaNivelId = rs.getLong("docente_materia_nivel_id");
                        inicio = rs.getTimestamp("inicio_utc");
                        fin = rs.getTimestamp("fin_utc");
                    }
                }

                long estudianteDbId = resolveEstudianteId(conn, estudianteId);
                long saldoSesionId;
                try (PreparedStatement balance = conn.prepareStatement("""
                        SELECT ss.id
                        FROM SALDOS_SESION ss
                        WHERE ss.estudiante_id = ?
                          AND ss.estado = 'activo'
                          AND ss.sesiones_disponibles > (
                            SELECT COUNT(*) FROM CLASES c
                            WHERE c.saldo_sesion_id = ss.id
                              AND c.estado IN ('solicitada', 'confirmada', 'en_curso')
                          )
                          AND (ss.vence_en IS NULL OR ss.vence_en > UTC_TIMESTAMP(6))
                        ORDER BY COALESCE(ss.vence_en, '9999-12-31') ASC, ss.id ASC
                        LIMIT 1 FOR UPDATE
                        """)) {
                    balance.setLong(1, estudianteDbId);
                    try (ResultSet rs = balance.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("SIN_SESIONES_DISPONIBLES");
                        saldoSesionId = rs.getLong("id");
                    }
                }

                long reservationId;
                try (PreparedStatement stmt = conn.prepareStatement(insertSql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    stmt.setLong(1, estudianteDbId);
                    stmt.setLong(2, saldoSesionId);
                    stmt.setLong(3, disponibilidadId);
                    stmt.setLong(4, docenteMateriaNivelId);
                    stmt.setTimestamp(5, inicio);
                    stmt.setTimestamp(6, fin);
                    stmt.executeUpdate();
                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (!keys.next()) throw new IllegalStateException("No se pudo crear la reserva");
                        reservationId = keys.getLong(1);
                    }
                }

                conn.commit();
                return findById(reservationId).orElseThrow();
            } catch (SQLException | RuntimeException exception) {
                try { conn.rollback(); } catch (SQLException ignored) { }
                throw exception;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        } catch (SQLException exception) {
            throw new RuntimeException("Error al crear reserva", exception);
        }
    }

    @Override
    public Optional<ReservationResponse> findById(long id) {
        String sql = baseSelect() + " WHERE r.id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException exception) {
            throw new RuntimeException("Error al buscar reserva", exception);
        }
    }

    @Override
    public List<ReservationResponse> listAll() {
        String sql = baseSelect() + " ORDER BY r.creado_en DESC";
        return listQuery(sql);
    }

    @Override
    public List<ReservationResponse> listByEstudiante(long estudianteId) {
        String sql = baseSelect() + " WHERE r.estudiante_id = ? ORDER BY r.creado_en DESC";
        try (Connection conn = dataSource.getConnection()) {
            return listQuery(sql, resolveEstudianteId(conn, estudianteId));
        } catch (SQLException exception) {
            throw new RuntimeException("Error al listar reservas", exception);
        }
    }

    @Override
    public List<ReservationResponse> listByDocente(long docenteId) {
        String sql = """
                SELECT r.id, r.disponibilidad_docente_id AS disponibilidad_id,
                       eu.id AS estudiante_id, eu.nombre_completo AS estudiante_nombre,
                       du.id AS docente_id, du.nombre_completo AS docente_nombre,
                        COALESCE(c.paquete_id, 0) AS paquete_id,
                        COALESCE(c.paquete_nombre_snapshot, '') AS paquete_nombre,
                        m.id AS materia_id, m.nombre AS materia_nombre,
                        n.id AS nivel_id, n.nombre AS nivel_nombre,
                        r.inicio_programado_utc, r.fin_programado_utc,
                         r.inicio_real_utc, r.fin_real_utc, r.url_sesion,
                        r.estado, r.creado_en, r.actualizado_en
                 FROM CLASES r
                JOIN ESTUDIANTES e ON e.id = r.estudiante_id
                JOIN USUARIOS eu ON eu.id = e.usuario_id
                JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.id = r.docente_materia_nivel_id
                 JOIN DOCENTES d ON d.id = dmn.docente_id
                 JOIN USUARIOS du ON du.id = d.usuario_id
                 JOIN MATERIA_NIVEL mn ON mn.id = dmn.materia_nivel_id
                 JOIN MATERIAS m ON m.id = mn.materia_id
                 JOIN NIVELES_ACADEMICOS n ON n.id = mn.nivel_academico_id
                 LEFT JOIN SALDOS_SESION ss ON ss.id = r.saldo_sesion_id
                 LEFT JOIN COMPRAS c ON c.id = ss.compra_id
                WHERE d.id = ?
                ORDER BY r.creado_en DESC
                """;
        try (Connection conn = dataSource.getConnection()) {
            return listQuery(sql, resolveDocenteId(conn, docenteId));
        } catch (SQLException exception) {
            throw new RuntimeException("Error al listar reservas", exception);
        }
    }

    @Override
    public ReservationResponse updateStatus(long id, String nuevoEstado, String urlSesion) {
        String sql = "UPDATE CLASES SET estado = ?, url_sesion = COALESCE(?, url_sesion), respondida_en = COALESCE(respondida_en, ?), actualizado_en = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            String dbEstado = nuevoEstado;
            Timestamp now = Timestamp.from(Instant.now());
            stmt.setString(1, dbEstado);
            stmt.setString(2, urlSesion);
            stmt.setTimestamp(3, now);
            stmt.setTimestamp(4, now);
            stmt.setLong(5, id);
            stmt.executeUpdate();
            return findById(id).orElse(null);
        } catch (SQLException exception) {
            throw new RuntimeException("Error al actualizar estado de reserva", exception);
        }
    }

    @Override
    public ReservationResponse markNoShow(long id, long actorId) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                long saldoId;
                try (PreparedStatement stmt = conn.prepareStatement("""
                        SELECT c.saldo_sesion_id
                        FROM CLASES c
                        JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.id = c.docente_materia_nivel_id
                        JOIN DOCENTES d ON d.id = dmn.docente_id
                        WHERE c.id = ? AND c.estado = 'confirmada' AND d.usuario_id = ?
                        FOR UPDATE
                        """)) {
                    stmt.setLong(1, id);
                    stmt.setLong(2, actorId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("CLASE_NO_CONFIRMADA");
                        saldoId = rs.getLong("saldo_sesion_id");
                    }
                }
                consumeSession(conn, saldoId);
                markPurchaseExhausted(conn, saldoId);
                try (PreparedStatement stmt = conn.prepareStatement("""
                        UPDATE CLASES
                        SET estado = 'no_asistio', respondida_en = UTC_TIMESTAMP(6), actualizado_en = UTC_TIMESTAMP(6)
                        WHERE id = ? AND estado = 'confirmada'
                        """)) {
                    stmt.setLong(1, id);
                    if (stmt.executeUpdate() != 1) throw new IllegalArgumentException("CLASE_NO_CONFIRMADA");
                }
                registerConsumption(conn, saldoId, id, actorId, "Credito consumido por inasistencia del estudiante");
                conn.commit();
            } catch (SQLException | RuntimeException exception) {
                conn.rollback();
                throw exception;
            } finally {
                conn.setAutoCommit(true);
            }
            return findById(id).orElseThrow();
        } catch (SQLException exception) {
            throw new RuntimeException("Error al registrar inasistencia", exception);
        }
    }

    @Override
    public ReservationResponse start(long id, long actorId) {
        String updateClass = """
                UPDATE CLASES c
                JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.id = c.docente_materia_nivel_id
                JOIN DOCENTES d ON d.id = dmn.docente_id
                SET c.estado = 'en_curso', c.inicio_real_utc = UTC_TIMESTAMP(6)
                WHERE c.id = ? AND c.estado = 'confirmada' AND d.usuario_id = ?
                """;
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement stmt = conn.prepareStatement(updateClass)) {
                    stmt.setLong(1, id);
                    stmt.setLong(2, actorId);
                    if (stmt.executeUpdate() != 1) throw new IllegalArgumentException("CLASE_NO_CONFIRMADA");
                }
                try (PreparedStatement stmt = conn.prepareStatement("""
                        INSERT INTO CONTROLES_CLASE (clase_id, estado, iniciada_en, iniciada_por_usuario_id)
                        VALUES (?, 'en_curso', UTC_TIMESTAMP(6), ?)
                        ON DUPLICATE KEY UPDATE estado = 'en_curso',
                          iniciada_en = COALESCE(iniciada_en, VALUES(iniciada_en)),
                          iniciada_por_usuario_id = COALESCE(iniciada_por_usuario_id, VALUES(iniciada_por_usuario_id))
                        """)) {
                    stmt.setLong(1, id);
                    stmt.setLong(2, actorId);
                    stmt.executeUpdate();
                }
                conn.commit();
            } catch (SQLException | RuntimeException exception) {
                conn.rollback();
                throw exception;
            } finally {
                conn.setAutoCommit(true);
            }
            return findById(id).orElseThrow();
        } catch (SQLException exception) {
            throw new RuntimeException("Error al iniciar clase", exception);
        }
    }

    @Override
    public ReservationResponse finish(long id, long actorId) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                long saldoId;
                try (PreparedStatement stmt = conn.prepareStatement("""
                        SELECT c.saldo_sesion_id
                        FROM CLASES c
                        JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.id = c.docente_materia_nivel_id
                        JOIN DOCENTES d ON d.id = dmn.docente_id
                        WHERE c.id = ? AND c.estado = 'en_curso' AND d.usuario_id = ?
                        FOR UPDATE
                        """)) {
                    stmt.setLong(1, id);
                    stmt.setLong(2, actorId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("CLASE_NO_EN_CURSO");
                        saldoId = rs.getLong("saldo_sesion_id");
                    }
                }
                consumeSession(conn, saldoId);
                try (PreparedStatement stmt = conn.prepareStatement("""
                        UPDATE CLASES SET estado = 'completada', fin_real_utc = UTC_TIMESTAMP(6) WHERE id = ?
                        """)) {
                    stmt.setLong(1, id);
                    stmt.executeUpdate();
                }
                try (PreparedStatement stmt = conn.prepareStatement("""
                        UPDATE CONTROLES_CLASE
                        SET estado = 'finalizada', finalizada_en = UTC_TIMESTAMP(6), finalizada_por_usuario_id = ?
                        WHERE clase_id = ?
                        """)) {
                    stmt.setLong(1, actorId);
                    stmt.setLong(2, id);
                    stmt.executeUpdate();
                }
                registerConsumption(conn, saldoId, id, actorId, "Credito consumido al completar la clase");
                conn.commit();
            } catch (SQLException | RuntimeException exception) {
                conn.rollback();
                throw exception;
            } finally {
                conn.setAutoCommit(true);
            }
            return findById(id).orElseThrow();
        } catch (SQLException exception) {
            throw new RuntimeException("Error al finalizar clase", exception);
        }
    }

    @Override
    public boolean existsActiveReservation(long disponibilidadId) {
        String sql = "SELECT COUNT(*) FROM CLASES WHERE disponibilidad_docente_id = ? AND estado IN ('solicitada','confirmada','en_curso')";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, disponibilidadId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException exception) {
            throw new RuntimeException("Error al verificar reserva activa", exception);
        }
    }

    private void consumeSession(Connection conn, long saldoId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("""
                UPDATE SALDOS_SESION
                SET sesiones_consumidas = sesiones_consumidas + 1,
                    estado = CASE WHEN sesiones_consumidas + 1 >= sesiones_asignadas THEN 'agotado' ELSE 'activo' END
                WHERE id = ? AND sesiones_consumidas < sesiones_asignadas
                """)) {
            stmt.setLong(1, saldoId);
            if (stmt.executeUpdate() != 1) throw new IllegalArgumentException("SIN_SESIONES_DISPONIBLES");
        }
    }

    private void markPurchaseExhausted(Connection conn, long saldoId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("""
                UPDATE COMPRAS c
                JOIN SALDOS_SESION ss ON ss.compra_id = c.id
                SET c.estado = 'agotada'
                WHERE ss.id = ? AND ss.estado = 'agotado' AND c.estado = 'aprobada'
                """)) {
            stmt.setLong(1, saldoId);
            stmt.executeUpdate();
        }
    }

    private void registerConsumption(Connection conn, long saldoId, long classId, long actorId, String description) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("""
                INSERT INTO MOVIMIENTOS_SALDO
                  (saldo_sesion_id, clase_id, tipo, cantidad, descripcion, creado_por_usuario_id)
                VALUES (?, ?, 'consumo', -1, ?, ?)
                """)) {
            stmt.setLong(1, saldoId);
            stmt.setLong(2, classId);
            stmt.setString(3, description);
            stmt.setLong(4, actorId);
            stmt.executeUpdate();
        }
    }

    private List<ReservationResponse> listQuery(String sql, Object... params) {
        List<ReservationResponse> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                if (params[i] instanceof Long l) {
                    stmt.setLong(i + 1, l);
                } else {
                    stmt.setObject(i + 1, params[i]);
                }
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException exception) {
            throw new RuntimeException("Error al listar reservas", exception);
        }
    }

    private ReservationResponse mapRow(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long disponibilidadId = rs.getLong("disponibilidad_id");
        long estudianteId = rs.getLong("estudiante_id");
        long paqueteId = rs.getLong("paquete_id");
        String paqueteNombre = rs.getString("paquete_nombre");
        String estado = rs.getString("estado");
        Instant creadoEn = rs.getTimestamp("creado_en").toInstant();
        Instant actualizadoEn = rs.getTimestamp("actualizado_en") != null
                ? rs.getTimestamp("actualizado_en").toInstant() : creadoEn;

        long docenteId = rs.getLong("docente_id");
        String estudianteNombre = rs.getString("estudiante_nombre");
        String docenteNombre = rs.getString("docente_nombre");
        Instant fechaInicio = rs.getTimestamp("inicio_programado_utc").toInstant();
        Instant fechaFin = rs.getTimestamp("fin_programado_utc").toInstant();

        Timestamp inicioReal = rs.getTimestamp("inicio_real_utc");
        Timestamp finReal = rs.getTimestamp("fin_real_utc");
        return new ReservationResponse(
                id, disponibilidadId, estudianteId, estudianteNombre,
                docenteId, docenteNombre, paqueteId, paqueteNombre,
                rs.getLong("materia_id"), rs.getString("materia_nombre"),
                rs.getLong("nivel_id"), rs.getString("nivel_nombre"),
                fechaInicio, fechaFin,
                inicioReal != null ? inicioReal.toInstant() : null,
                finReal != null ? finReal.toInstant() : null,
                rs.getString("url_sesion"),
                estado, creadoEn, actualizadoEn
        );
    }

    private String baseSelect() {
        return """
                SELECT r.id, r.disponibilidad_docente_id AS disponibilidad_id,
                       eu.id AS estudiante_id, eu.nombre_completo AS estudiante_nombre,
                       du.id AS docente_id, du.nombre_completo AS docente_nombre,
                       COALESCE(c.paquete_id, 0) AS paquete_id,
                       COALESCE(c.paquete_nombre_snapshot, '') AS paquete_nombre,
                       m.id AS materia_id, m.nombre AS materia_nombre,
                       n.id AS nivel_id, n.nombre AS nivel_nombre,
                       r.inicio_programado_utc, r.fin_programado_utc,
                        r.inicio_real_utc, r.fin_real_utc, r.url_sesion,
                       r.estado, r.creado_en, r.actualizado_en
                 FROM CLASES r
                JOIN ESTUDIANTES e ON e.id = r.estudiante_id
                JOIN USUARIOS eu ON eu.id = e.usuario_id
                JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.id = r.docente_materia_nivel_id
                JOIN DOCENTES d ON d.id = dmn.docente_id
                JOIN USUARIOS du ON du.id = d.usuario_id
                 JOIN MATERIA_NIVEL mn ON mn.id = dmn.materia_nivel_id
                 JOIN MATERIAS m ON m.id = mn.materia_id
                 JOIN NIVELES_ACADEMICOS n ON n.id = mn.nivel_academico_id
                 LEFT JOIN SALDOS_SESION ss ON ss.id = r.saldo_sesion_id
                 LEFT JOIN COMPRAS c ON c.id = ss.compra_id
                 """;
    }

    private long resolveEstudianteId(Connection conn, long id) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT id FROM ESTUDIANTES WHERE usuario_id = ? AND eliminado_en IS NULL")) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        return id;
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

}
