package com.capvedu.repository;

import com.capvedu.dto.DashboardResponse;
import com.capvedu.dto.LevelResponse;
import com.capvedu.dto.SubjectResponse;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcAcademicRepository implements AcademicRepository {
    private final DataSource dataSource;

    public JdbcAcademicRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<LevelResponse> listLevels() {
        String sql = "SELECT id, nombre, descripcion, activo FROM NIVELES_ACADEMICOS WHERE eliminado_en IS NULL ORDER BY nombre";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<LevelResponse> levels = new ArrayList<>();
            while (result.next()) {
                levels.add(mapLevel(result));
            }
            return levels;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible listar niveles", exception);
        }
    }

    @Override
    public Optional<LevelResponse> findLevel(long id) {
        String sql = "SELECT id, nombre, descripcion, activo FROM NIVELES_ACADEMICOS WHERE id = ? AND eliminado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapLevel(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar el nivel", exception);
        }
    }

    @Override
    public LevelResponse createLevel(String name, String description) {
        String sql = "INSERT INTO NIVELES_ACADEMICOS (nombre, descripcion, activo) VALUES (?, ?, 1)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name.trim());
            statement.setString(2, clean(description));
            statement.executeUpdate();
            long id = generatedId(statement);
            return findLevel(id).orElseThrow();
        } catch (SQLIntegrityConstraintViolationException exception) {
            throw new DuplicateNameException(name);
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible crear el nivel", exception);
        }
    }

    @Override
    public boolean deleteLevel(long id) {
        String sql = "UPDATE NIVELES_ACADEMICOS SET activo = 0, eliminado_en = UTC_TIMESTAMP(6) WHERE id = ? AND eliminado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible eliminar el nivel", exception);
        }
    }

    @Override
    public List<SubjectResponse> listSubjects() {
        String sql = "SELECT id, nombre, descripcion, activa FROM MATERIAS WHERE eliminado_en IS NULL ORDER BY nombre";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<SubjectResponse> subjects = new ArrayList<>();
            while (result.next()) {
                subjects.add(mapSubject(connection, result));
            }
            return subjects;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible listar materias", exception);
        }
    }

    @Override
    public Optional<SubjectResponse> findSubject(long id) {
        String sql = "SELECT id, nombre, descripcion, activa FROM MATERIAS WHERE id = ? AND eliminado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapSubject(connection, result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar la materia", exception);
        }
    }

    @Override
    public SubjectResponse createSubject(String name, String description, List<Long> levelIds) {
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                ensureLevelsExist(connection, levelIds);
                long subjectId = insertSubject(connection, name, description);
                replaceSubjectLevels(connection, subjectId, levelIds);
                connection.commit();
                connection.setAutoCommit(autoCommit);
                return findSubject(subjectId).orElseThrow();
            } catch (SQLIntegrityConstraintViolationException exception) {
                connection.rollback();
                throw new DuplicateNameException(name);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (DuplicateNameException exception) {
            throw exception;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible crear la materia", exception);
        }
    }

    @Override
    public SubjectResponse replaceSubjectLevels(long subjectId, List<Long> levelIds) {
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                if (findSubject(subjectId).isEmpty()) {
                    connection.rollback();
                    return null;
                }
                ensureLevelsExist(connection, levelIds);
                replaceSubjectLevels(connection, subjectId, levelIds);
                connection.commit();
                connection.setAutoCommit(autoCommit);
                return findSubject(subjectId).orElse(null);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar niveles de materia", exception);
        }
    }

    @Override
    public boolean deleteSubject(long id) {
        String sql = "UPDATE MATERIAS SET activa = 0, eliminado_en = UTC_TIMESTAMP(6) WHERE id = ? AND eliminado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible eliminar la materia", exception);
        }
    }

    @Override
    public DashboardResponse dashboard() {
        try (Connection connection = dataSource.getConnection()) {
            return new DashboardResponse(
                    count(connection, "SELECT COUNT(*) FROM ESTUDIANTES"),
                    count(connection, "SELECT COUNT(*) FROM DOCENTES WHERE eliminado_en IS NULL"),
                    count(connection, "SELECT COUNT(*) FROM PAQUETES WHERE eliminado_en IS NULL"),
                    count(connection, "SELECT COUNT(*) FROM CLASES"),
                    count(connection, "SELECT COUNT(*) FROM COMPROBANTES_PAGO WHERE estado = 'en_revision'"),
                    count(connection, "SELECT COUNT(*) FROM NIVELES_ACADEMICOS WHERE eliminado_en IS NULL"),
                    count(connection, "SELECT COUNT(*) FROM MATERIAS WHERE eliminado_en IS NULL")
            );
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar el dashboard", exception);
        }
    }

    private long insertSubject(Connection connection, String name, String description) throws SQLException {
        String sql = "INSERT INTO MATERIAS (nombre, descripcion, activa) VALUES (?, ?, 1)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name.trim());
            statement.setString(2, clean(description));
            statement.executeUpdate();
            return generatedId(statement);
        }
    }

    private void replaceSubjectLevels(Connection connection, long subjectId, List<Long> levelIds) throws SQLException {
        try (PreparedStatement deactivate = connection.prepareStatement(
                "UPDATE MATERIA_NIVEL SET activo = 0 WHERE materia_id = ?")) {
            deactivate.setLong(1, subjectId);
            deactivate.executeUpdate();
        }
        for (Long levelId : levelIds) {
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO MATERIA_NIVEL (materia_id, nivel_academico_id, activo) VALUES (?, ?, 1) "
                            + "ON DUPLICATE KEY UPDATE activo = 1")) {
                insert.setLong(1, subjectId);
                insert.setLong(2, levelId);
                insert.executeUpdate();
            }
        }
    }

    private void ensureLevelsExist(Connection connection, List<Long> levelIds) throws SQLException {
        if (levelIds == null || levelIds.isEmpty()) {
            return;
        }
        for (Long levelId : levelIds) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT 1 FROM NIVELES_ACADEMICOS WHERE id = ? AND eliminado_en IS NULL")) {
                statement.setLong(1, levelId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new IllegalArgumentException("Nivel inexistente: " + levelId);
                    }
                }
            }
        }
    }

    private SubjectResponse mapSubject(Connection connection, ResultSet result) throws SQLException {
        long subjectId = result.getLong("id");
        return new SubjectResponse(
                subjectId,
                result.getString("nombre"),
                result.getString("descripcion"),
                result.getBoolean("activa"),
                levelsForSubject(connection, subjectId)
        );
    }

    private List<LevelResponse> levelsForSubject(Connection connection, long subjectId) throws SQLException {
        String sql = """
                SELECT n.id, n.nombre, n.descripcion, n.activo
                FROM MATERIA_NIVEL mn
                JOIN NIVELES_ACADEMICOS n ON n.id = mn.nivel_academico_id
                WHERE mn.materia_id = ? AND mn.activo = 1 AND n.eliminado_en IS NULL
                ORDER BY n.nombre
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, subjectId);
            try (ResultSet result = statement.executeQuery()) {
                List<LevelResponse> levels = new ArrayList<>();
                while (result.next()) {
                    levels.add(mapLevel(result));
                }
                return levels;
            }
        }
    }

    private LevelResponse mapLevel(ResultSet result) throws SQLException {
        return new LevelResponse(
                result.getLong("id"),
                result.getString("nombre"),
                result.getString("descripcion"),
                result.getBoolean("activo")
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

    private long count(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getLong(1);
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
