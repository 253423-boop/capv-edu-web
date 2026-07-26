package com.capvedu.repository;

import com.capvedu.dto.SubjectLevelAssignment;
import com.capvedu.dto.TeacherDetailResponse;
import com.capvedu.dto.TeacherListResponse;
import com.capvedu.dto.TeachingAssignment;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcTeacherRepository implements TeacherRepository {
    private final DataSource dataSource;

    public JdbcTeacherRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public TeacherDetailResponse createTeacher(long userId, String nombre, List<SubjectLevelAssignment> assignments) {
        // teacher profile row is created by JdbcUserRepository.insertRoleProfile;
        // this method only stores the subject-level assignments
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                long docenteId = docenteIdByUserId(connection, userId)
                        .orElseThrow(() -> new IllegalStateException("Docente no encontrado para usuario " + userId));
                replaceAssignments(connection, docenteId, assignments);
                connection.commit();
                connection.setAutoCommit(autoCommit);
                return findTeacherById(docenteId).orElseThrow();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible crear el docente", exception);
        }
    }

    @Override
    public Optional<TeacherDetailResponse> findTeacherById(long id) {
        String sql = """
                SELECT d.id, u.id AS usuario_id, u.nombre_completo, u.correo, u.estado,
                       COALESCE(AVG(c.puntuacion), 0) AS promedio, COUNT(c.id) AS num_calificaciones
                FROM DOCENTES d
                JOIN USUARIOS u ON u.id = d.usuario_id
                LEFT JOIN CALIFICACIONES c ON c.docente_id = d.id
                WHERE d.id = ? AND u.eliminado_en IS NULL AND d.eliminado_en IS NULL
                GROUP BY d.id, u.id, u.nombre_completo, u.correo, u.estado
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapDetail(connection, result));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar el docente", exception);
        }
    }

    @Override
    public List<TeacherListResponse> listTeachers(String nombre, int page, int pageSize) {
        StringBuilder sql = new StringBuilder("""
                SELECT d.id, u.id AS usuario_id, u.nombre_completo, u.correo, u.estado,
                       COALESCE(AVG(c.puntuacion), 0) AS promedio, COUNT(c.id) AS num_calificaciones
                FROM DOCENTES d
                JOIN USUARIOS u ON u.id = d.usuario_id
                LEFT JOIN CALIFICACIONES c ON c.docente_id = d.id
                WHERE u.eliminado_en IS NULL AND d.eliminado_en IS NULL
                """);
        List<Object> params = new ArrayList<>();
        if (nombre != null && !nombre.isBlank()) {
            sql.append(" AND u.nombre_completo LIKE ?");
            params.add("%" + nombre.trim() + "%");
        }
        sql.append(" GROUP BY d.id, u.id, u.nombre_completo, u.correo, u.estado");
        sql.append(" ORDER BY u.nombre_completo");
        sql.append(" LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((long) (page - 1) * pageSize);

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet result = statement.executeQuery()) {
                List<TeacherListResponse> list = new ArrayList<>();
                while (result.next()) {
                    list.add(mapList(connection, result));
                }
                return list;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible listar docentes", exception);
        }
    }

    @Override
    public int countTeachers(String nombre) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*) FROM DOCENTES d
                JOIN USUARIOS u ON u.id = d.usuario_id
                WHERE u.eliminado_en IS NULL AND d.eliminado_en IS NULL
                """);
        if (nombre != null && !nombre.isBlank()) {
            sql.append(" AND u.nombre_completo LIKE ?");
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            if (nombre != null && !nombre.isBlank()) {
                statement.setString(1, "%" + nombre.trim() + "%");
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible contar docentes", exception);
        }
    }

    @Override
    public TeacherDetailResponse updateTeacher(long id, String nombre, List<SubjectLevelAssignment> assignments) {
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                if (nombre != null) {
                    updateTeacherName(connection, id, nombre);
                }
                if (assignments != null) {
                    replaceAssignments(connection, id, assignments);
                }
                connection.commit();
                connection.setAutoCommit(autoCommit);
                return findTeacherById(id).orElse(null);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar el docente", exception);
        }
    }

    @Override
    public boolean docenteHasSubjectAtLevel(long docenteId, long nivelId, long materiaId) {
        String sql = """
                SELECT 1
                FROM DOCENTE_MATERIA_NIVEL dmn
                JOIN MATERIA_NIVEL mn ON mn.id = dmn.materia_nivel_id
                WHERE dmn.docente_id = ?
                  AND mn.nivel_academico_id = ?
                  AND mn.materia_id = ?
                  AND dmn.activo = 1
                  AND mn.activo = 1
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, docenteId);
            statement.setLong(2, nivelId);
            statement.setLong(3, materiaId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible verificar asignación docente", exception);
        }
    }

    @Override
    public boolean teacherExists(long id) {
        String sql = "SELECT 1 FROM DOCENTES WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible verificar existencia del docente", exception);
        }
    }

    private void updateTeacherName(Connection connection, long docenteId, String nombre) throws SQLException {
        String sql = """
                UPDATE USUARIOS u
                JOIN DOCENTES d ON d.usuario_id = u.id
                SET u.nombre_completo = ?
                WHERE d.id = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nombre.trim());
            statement.setLong(2, docenteId);
            statement.executeUpdate();
        }
    }

    private void replaceAssignments(Connection connection, long docenteId, List<SubjectLevelAssignment> assignments) throws SQLException {
        try (PreparedStatement deactivate = connection.prepareStatement(
                "UPDATE DOCENTE_MATERIA_NIVEL SET activo = 0 WHERE docente_id = ?")) {
            deactivate.setLong(1, docenteId);
            deactivate.executeUpdate();
        }
        if (assignments == null) {
            return;
        }
        for (SubjectLevelAssignment a : assignments) {
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO DOCENTE_MATERIA_NIVEL (docente_id, materia_nivel_id, activo)
                    SELECT ?, mn.id, 1
                    FROM MATERIA_NIVEL mn
                    WHERE mn.materia_id = ? AND mn.nivel_academico_id = ? AND mn.activo = 1
                    ON DUPLICATE KEY UPDATE activo = 1
                    """)) {
                insert.setLong(1, docenteId);
                insert.setLong(2, a.materiaId());
                insert.setLong(3, a.nivelId());
                insert.executeUpdate();
            }
        }
    }

    private Optional<Long> docenteIdByUserId(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM DOCENTES WHERE usuario_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(result.getLong("id")) : Optional.empty();
            }
        }
    }

    private TeacherDetailResponse mapDetail(Connection connection, ResultSet result) throws SQLException {
        long id = result.getLong("id");
        return new TeacherDetailResponse(
                id,
                result.getString("nombre_completo"),
                result.getString("correo"),
                result.getString("estado"),
                result.getDouble("promedio"),
                result.getLong("num_calificaciones"),
                assignmentsForTeacher(connection, id)
        );
    }

    private TeacherListResponse mapList(Connection connection, ResultSet result) throws SQLException {
        long id = result.getLong("id");
        return new TeacherListResponse(
                id,
                result.getLong("usuario_id"),
                result.getString("nombre_completo"),
                result.getString("correo"),
                result.getString("estado"),
                result.getDouble("promedio"),
                result.getLong("num_calificaciones"),
                assignmentsForTeacher(connection, id)
        );
    }

    private List<TeachingAssignment> assignmentsForTeacher(Connection connection, long docenteId) throws SQLException {
        String sql = """
                SELECT mn.materia_id, m.nombre AS materia_nombre,
                       mn.nivel_academico_id, n.nombre AS nivel_nombre
                FROM DOCENTE_MATERIA_NIVEL dmn
                JOIN MATERIA_NIVEL mn ON mn.id = dmn.materia_nivel_id AND mn.activo = 1
                JOIN MATERIAS m ON m.id = mn.materia_id AND m.eliminado_en IS NULL
                JOIN NIVELES_ACADEMICOS n ON n.id = mn.nivel_academico_id AND n.eliminado_en IS NULL
                WHERE dmn.docente_id = ? AND dmn.activo = 1
                ORDER BY m.nombre, n.nombre
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, docenteId);
            try (ResultSet result = statement.executeQuery()) {
                List<TeachingAssignment> list = new ArrayList<>();
                while (result.next()) {
                    list.add(new TeachingAssignment(
                            result.getLong("materia_id"),
                            result.getString("materia_nombre"),
                            result.getLong("nivel_academico_id"),
                            result.getString("nivel_nombre")
                    ));
                }
                return list;
            }
        }
    }
}
