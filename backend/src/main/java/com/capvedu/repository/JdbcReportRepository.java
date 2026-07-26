package com.capvedu.repository;

import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JdbcReportRepository implements ReportRepository {
    private final HikariDataSource dataSource;

    public JdbcReportRepository(HikariDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Map<String, Object> operativos() {
        return queryOne("SELECT * FROM VW_DASHBOARD_ADMINISTRADOR");
    }

    @Override
    public List<Map<String, Object>> demandaMateria(Instant desde, Instant hasta) {
        return queryMany("""
                SELECT m.id AS materia_id, m.nombre AS materia, COUNT(c.id) AS total_clases
                FROM MATERIAS m
                LEFT JOIN MATERIA_NIVEL mn ON mn.materia_id = m.id
                LEFT JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.materia_nivel_id = mn.id
                LEFT JOIN CLASES c ON c.docente_materia_nivel_id = dmn.id
                  AND (? IS NULL OR c.inicio_programado_utc >= ?)
                  AND (? IS NULL OR c.inicio_programado_utc < ?)
                WHERE m.eliminado_en IS NULL
                GROUP BY m.id, m.nombre
                ORDER BY total_clases DESC, materia
                """, bound(desde), bound(desde), bound(hasta), bound(hasta));
    }

    @Override
    public List<Map<String, Object>> demandaNivel(Instant desde, Instant hasta) {
        return queryMany("""
                SELECT n.id AS nivel_academico_id, n.nombre AS nivel_academico, COUNT(c.id) AS total_clases
                FROM NIVELES_ACADEMICOS n
                LEFT JOIN MATERIA_NIVEL mn ON mn.nivel_academico_id = n.id
                LEFT JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.materia_nivel_id = mn.id
                LEFT JOIN CLASES c ON c.docente_materia_nivel_id = dmn.id
                  AND (? IS NULL OR c.inicio_programado_utc >= ?)
                  AND (? IS NULL OR c.inicio_programado_utc < ?)
                WHERE n.eliminado_en IS NULL
                GROUP BY n.id, n.nombre
                ORDER BY total_clases DESC, nivel_academico
                """, bound(desde), bound(desde), bound(hasta), bound(hasta));
    }

    @Override
    public List<Map<String, Object>> horariosSolicitados(Instant desde, Instant hasta) {
        return queryMany("""
                SELECT DAYOFWEEK(inicio_programado_utc) AS numero_dia_semana,
                       HOUR(inicio_programado_utc) AS hora_inicio, COUNT(*) AS total_clases
                FROM CLASES
                WHERE (? IS NULL OR inicio_programado_utc >= ?)
                  AND (? IS NULL OR inicio_programado_utc < ?)
                GROUP BY DAYOFWEEK(inicio_programado_utc), HOUR(inicio_programado_utc)
                ORDER BY total_clases DESC, numero_dia_semana, hora_inicio
                """, bound(desde), bound(desde), bound(hasta), bound(hasta));
    }

    @Override
    public List<Map<String, Object>> sesionesPorDocente(Instant desde, Instant hasta) {
        return queryMany("""
                SELECT d.id AS docente_id, u.nombre_completo AS docente, COUNT(c.id) AS clases_completadas
                FROM DOCENTES d
                INNER JOIN USUARIOS u ON u.id = d.usuario_id
                LEFT JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.docente_id = d.id
                LEFT JOIN CLASES c ON c.docente_materia_nivel_id = dmn.id
                  AND c.estado = 'completada'
                  AND (? IS NULL OR c.inicio_programado_utc >= ?)
                  AND (? IS NULL OR c.inicio_programado_utc < ?)
                WHERE d.eliminado_en IS NULL
                GROUP BY d.id, u.nombre_completo
                ORDER BY clases_completadas DESC, docente
                """, bound(desde), bound(desde), bound(hasta), bound(hasta));
    }

    @Override
    public List<Map<String, Object>> docentesMejorCalificados(int limite, Instant desde, Instant hasta) {
        return queryMany("""
                SELECT d.id AS docente_id, u.nombre_completo AS docente,
                       ROUND(AVG(c.puntuacion), 2) AS promedio_calificacion,
                       COUNT(c.id) AS total_calificaciones
                FROM DOCENTES d
                INNER JOIN USUARIOS u ON u.id = d.usuario_id
                LEFT JOIN CALIFICACIONES c ON c.docente_id = d.id
                  AND (? IS NULL OR c.creado_en >= ?)
                  AND (? IS NULL OR c.creado_en < ?)
                WHERE d.eliminado_en IS NULL
                GROUP BY d.id, u.nombre_completo
                HAVING COUNT(c.id) > 0
                ORDER BY promedio_calificacion DESC, total_calificaciones DESC
                LIMIT ?
                """, bound(desde), bound(desde), bound(hasta), bound(hasta), limite);
    }

    @Override
    public List<Map<String, Object>> paquetesMasSeleccionados(Instant desde, Instant hasta) {
        return queryMany("""
                SELECT p.id AS paquete_id, p.nombre AS paquete, COUNT(c.id) AS total_selecciones,
                       SUM(CASE WHEN c.estado IN ('aprobada', 'agotada') THEN 1 ELSE 0 END) AS compras_aprobadas
                FROM PAQUETES p
                LEFT JOIN COMPRAS c ON c.paquete_id = p.id
                  AND (? IS NULL OR c.seleccionada_en >= ?)
                  AND (? IS NULL OR c.seleccionada_en < ?)
                WHERE p.eliminado_en IS NULL
                GROUP BY p.id, p.nombre
                ORDER BY total_selecciones DESC, paquete
                """, bound(desde), bound(desde), bound(hasta), bound(hasta));
    }

    @Override
    public List<Map<String, Object>> comprobantesPorEstado() {
        return queryMany("SELECT * FROM VW_COMPROBANTES_POR_ESTADO ORDER BY estado");
    }

    @Override
    public List<Map<String, Object>> reservasPorEstado(Instant desde, Instant hasta) {
        return queryMany("""
                SELECT estado, COUNT(*) AS total
                FROM CLASES
                WHERE (? IS NULL OR inicio_programado_utc >= ?)
                  AND (? IS NULL OR inicio_programado_utc < ?)
                GROUP BY estado ORDER BY estado
                """, bound(desde), bound(desde), bound(hasta), bound(hasta));
    }

    @Override
    public List<Map<String, Object>> sesionesPorPeriodo(Instant desde, Instant hasta) {
        return queryMany("""
                SELECT DATE(inicio_programado_utc) AS fecha, estado, COUNT(*) AS total
                FROM CLASES
                WHERE (? IS NULL OR inicio_programado_utc >= ?)
                  AND (? IS NULL OR inicio_programado_utc < ?)
                GROUP BY DATE(inicio_programado_utc), estado
                ORDER BY fecha, estado
                """, bound(desde), bound(desde), bound(hasta), bound(hasta));
    }

    private Timestamp bound(Instant value) {
        return value == null ? null : Timestamp.from(value);
    }

    private Map<String, Object> queryOne(String sql, Object... params) {
        List<Map<String, Object>> rows = queryMany(sql, params);
        return rows.isEmpty() ? Map.of() : rows.get(0);
    }

    private List<Map<String, Object>> queryMany(String sql, Object... params) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                List<Map<String, Object>> rows = new ArrayList<>();
                ResultSetMetaData meta = result.getMetaData();
                while (result.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        row.put(meta.getColumnLabel(i), result.getObject(i));
                    }
                    rows.add(row);
                }
                return rows;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar reportes", exception);
        }
    }
}
