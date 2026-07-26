package com.capvedu.repository;

import com.capvedu.dto.GradeResponse;
import com.zaxxer.hikari.HikariDataSource;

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

public final class JdbcGradeRepository implements GradeRepository {
    private final HikariDataSource dataSource;
    @SuppressWarnings("unused")
    private final UserRepository userRepository;

    public JdbcGradeRepository(HikariDataSource dataSource, UserRepository userRepository) {
        this.dataSource = dataSource;
        this.userRepository = userRepository;
    }

    @Override
    public GradeResponse create(long claseId, long estudianteId, int estrellas, String comentario) {
        String sql = """
                INSERT INTO CALIFICACIONES (clase_id, estudiante_id, docente_id, puntuacion, comentario)
                SELECT c.id, e.id, dmn.docente_id, ?, ?
                FROM CLASES c
                JOIN ESTUDIANTES e ON e.id = c.estudiante_id
                JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.id = c.docente_materia_nivel_id
                WHERE c.id = ? AND (e.id = ? OR e.usuario_id = ?)
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, estrellas);
            statement.setString(2, comentario);
            statement.setLong(3, claseId);
            statement.setLong(4, estudianteId);
            statement.setLong(5, estudianteId);
            statement.executeUpdate();
            long id = generatedId(statement);
            return findById(id).orElseThrow();
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible crear la calificación", exception);
        }
    }

    @Override
    public List<GradeResponse> listAll() {
        return many(baseSelect() + " ORDER BY c.creado_en DESC");
    }

    @Override
    public List<GradeResponse> listByEstudiante(long estudianteId) {
        return many(baseSelect() + " WHERE e.id = ? OR eu.id = ? ORDER BY c.creado_en DESC", estudianteId, estudianteId);
    }

    @Override
    public List<GradeResponse> listByDocente(long docenteId) {
        return many(baseSelect() + " WHERE d.id = ? OR du.id = ? ORDER BY c.creado_en DESC", docenteId, docenteId);
    }

    @Override
    public Optional<GradeResponse> findByClaseId(long claseId) {
        return one(baseSelect() + " WHERE c.clase_id = ?", claseId);
    }

    private Optional<GradeResponse> findById(long id) {
        return one(baseSelect() + " WHERE c.id = ?", id);
    }

    private Optional<GradeResponse> one(String sql, Object... params) {
        List<GradeResponse> list = many(sql, params);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<GradeResponse> many(String sql, Object... params) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                List<GradeResponse> list = new ArrayList<>();
                while (result.next()) {
                    list.add(map(result));
                }
                return list;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar calificaciones", exception);
        }
    }

    private String baseSelect() {
        return """
                SELECT c.id, c.clase_id, eu.id AS estudiante_id, eu.nombre_completo AS estudiante_nombre,
                       c.puntuacion, c.comentario, c.creado_en,
                       d.id AS docente_id, du.id AS docente_usuario_id
                FROM CALIFICACIONES c
                JOIN ESTUDIANTES e ON e.id = c.estudiante_id
                JOIN USUARIOS eu ON eu.id = e.usuario_id
                JOIN DOCENTES d ON d.id = c.docente_id
                JOIN USUARIOS du ON du.id = d.usuario_id
                """;
    }

    private GradeResponse map(ResultSet result) throws SQLException {
        Timestamp ts = result.getTimestamp("creado_en");
        return new GradeResponse(
                result.getLong("id"),
                result.getLong("clase_id"),
                result.getLong("estudiante_id"),
                result.getString("estudiante_nombre"),
                result.getInt("puntuacion"),
                result.getString("comentario"),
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
}
