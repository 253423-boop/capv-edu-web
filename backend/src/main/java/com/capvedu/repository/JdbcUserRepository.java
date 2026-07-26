package com.capvedu.repository;

import com.capvedu.model.AuthUser;
import com.capvedu.model.Role;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class JdbcUserRepository implements UserRepository {
    private final DataSource dataSource;

    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<AuthUser> findByNormalizedEmail(String email) {
        String sql = """
                SELECT u.id, u.nombre_completo, u.correo, u.contrasena_hash, u.estado, r.codigo AS rol
                FROM USUARIOS u
                JOIN ROLES r ON r.id = u.rol_id
                WHERE u.correo_normalizado = ? AND u.eliminado_en IS NULL
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalize(email));
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar el usuario por correo", exception);
        }
    }

    @Override
    public Optional<AuthUser> findById(long id) {
        String sql = """
                SELECT u.id, u.nombre_completo, u.correo, u.contrasena_hash, u.estado, r.codigo AS rol
                FROM USUARIOS u
                JOIN ROLES r ON r.id = u.rol_id
                WHERE u.id = ? AND u.eliminado_en IS NULL
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible consultar el usuario por ID", exception);
        }
    }

    @Override
    public AuthUser createStudent(String name, String email, String passwordHash) {
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                long roleId = studentRoleId(connection);
                long userId = insertUser(connection, roleId, name, email, passwordHash);
                insertStudent(connection, userId);
                connection.commit();
                connection.setAutoCommit(autoCommit);
                return findById(userId).orElseThrow();
            } catch (SQLIntegrityConstraintViolationException exception) {
                connection.rollback();
                throw new DuplicateEmailException(email);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (DuplicateEmailException exception) {
            throw exception;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible crear el estudiante", exception);
        }
    }

    @Override
    public AuthUser updateProfileName(long id, String name) {
        String sql = "UPDATE USUARIOS SET nombre_completo = ? WHERE id = ? AND eliminado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name.trim());
            statement.setLong(2, id);
            int updated = statement.executeUpdate();
            if (updated == 0) {
                return null;
            }
            return findById(id).orElse(null);
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar el perfil", exception);
        }
    }

    @Override
    public List<AuthUser> listByRole(Role role, String nombre, String correo, String estado, int page, int pageSize) {
        StringBuilder sql = new StringBuilder("""
                SELECT u.id, u.nombre_completo, u.correo, u.contrasena_hash, u.estado, r.codigo AS rol
                FROM USUARIOS u
                JOIN ROLES r ON r.id = u.rol_id
                WHERE r.codigo = ? AND u.eliminado_en IS NULL
                """);
        List<Object> params = new ArrayList<>();
        params.add(role.name());
        if (nombre != null && !nombre.isBlank()) {
            sql.append(" AND u.nombre_completo LIKE ?");
            params.add("%" + nombre.trim() + "%");
        }
        if (correo != null && !correo.isBlank()) {
            sql.append(" AND u.correo LIKE ?");
            params.add("%" + correo.trim() + "%");
        }
        if (estado != null && !estado.isBlank()) {
            sql.append(" AND u.estado = ?");
            params.add(estado.trim().toLowerCase(Locale.ROOT));
        }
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
                List<AuthUser> users = new ArrayList<>();
                while (result.next()) {
                    users.add(map(result));
                }
                return users;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible listar usuarios por rol", exception);
        }
    }

    @Override
    public int countByRole(Role role, String nombre, String correo, String estado) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*) FROM USUARIOS u
                JOIN ROLES r ON r.id = u.rol_id
                WHERE r.codigo = ? AND u.eliminado_en IS NULL
                """);
        List<Object> params = new ArrayList<>();
        params.add(role.name());
        if (nombre != null && !nombre.isBlank()) {
            sql.append(" AND u.nombre_completo LIKE ?");
            params.add("%" + nombre.trim() + "%");
        }
        if (correo != null && !correo.isBlank()) {
            sql.append(" AND u.correo LIKE ?");
            params.add("%" + correo.trim() + "%");
        }
        if (estado != null && !estado.isBlank()) {
            sql.append(" AND u.estado = ?");
            params.add(estado.trim().toLowerCase(Locale.ROOT));
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible contar usuarios por rol", exception);
        }
    }

    @Override
    public AuthUser createUser(String name, String email, String passwordHash, Role role) {
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                long roleId = roleId(connection, role);
                long userId = insertUser(connection, roleId, name, email, passwordHash);
                insertRoleProfile(connection, role, userId);
                connection.commit();
                connection.setAutoCommit(autoCommit);
                return findById(userId).orElseThrow();
            } catch (SQLIntegrityConstraintViolationException exception) {
                connection.rollback();
                throw new DuplicateEmailException(email);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (DuplicateEmailException exception) {
            throw exception;
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible crear el usuario", exception);
        }
    }

    @Override
    public AuthUser updateStatus(long id, String newEstado) {
        String sql = "UPDATE USUARIOS SET estado = ? WHERE id = ? AND eliminado_en IS NULL";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, newEstado.trim().toLowerCase(Locale.ROOT));
            statement.setLong(2, id);
            int updated = statement.executeUpdate();
            if (updated == 0) {
                return null;
            }
            return findById(id).orElse(null);
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible actualizar el estado del usuario", exception);
        }
    }

    @Override
    public boolean softDelete(long id) {
        String userSql = "UPDATE USUARIOS SET estado = 'inactivo', eliminado_en = UTC_TIMESTAMP(6) WHERE id = ? AND eliminado_en IS NULL";
        String assignmentsSql = """
                UPDATE DOCENTE_MATERIA_NIVEL dmn
                JOIN DOCENTES d ON d.id = dmn.docente_id
                SET dmn.activo = 0
                WHERE d.usuario_id = ? AND dmn.activo = 1
                """;
        String studentSql = """
                UPDATE ESTUDIANTES
                SET eliminado_en = UTC_TIMESTAMP(6)
                WHERE usuario_id = ? AND eliminado_en IS NULL
                """;
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement userStatement = connection.prepareStatement(userSql);
                 PreparedStatement assignmentsStatement = connection.prepareStatement(assignmentsSql);
                 PreparedStatement studentStatement = connection.prepareStatement(studentSql)) {
                userStatement.setLong(1, id);
                if (userStatement.executeUpdate() == 0) {
                    connection.rollback();
                    return false;
                }
                assignmentsStatement.setLong(1, id);
                assignmentsStatement.executeUpdate();
                studentStatement.setLong(1, id);
                studentStatement.executeUpdate();
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("No fue posible eliminar el usuario", exception);
        }
    }

    private long roleId(Connection connection, Role role) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM ROLES WHERE codigo = ? AND activo = 1")) {
            statement.setString(1, role.name());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalStateException("No existe el rol " + role.name() + " activo");
                }
                return result.getLong(1);
            }
        }
    }

    private void insertRoleProfile(Connection connection, Role role, long userId) throws SQLException {
        String table = switch (role) {
            case ESTUDIANTE -> "ESTUDIANTES";
            case DOCENTE -> "DOCENTES";
            case ADMINISTRADOR -> "USUARIOS";
        };
        if (role == Role.ADMINISTRADOR) {
            return;
        }
        String sql = "INSERT INTO " + table + " (usuario_id) VALUES (?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.executeUpdate();
        }
    }

    private long studentRoleId(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM ROLES WHERE codigo = 'ESTUDIANTE' AND activo = 1")) {
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalStateException("No existe el rol ESTUDIANTE activo");
                }
                return result.getLong(1);
            }
        }
    }

    private long insertUser(Connection connection, long roleId, String name, String email, String passwordHash) throws SQLException {
        String sql = """
                INSERT INTO USUARIOS (rol_id, nombre_completo, correo, contrasena_hash, estado)
                VALUES (?, ?, ?, ?, 'activo')
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, roleId);
            statement.setString(2, name.trim());
            statement.setString(3, email.trim());
            statement.setString(4, passwordHash);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se obtuvo ID generado para usuarios");
                }
                return keys.getLong(1);
            }
        }
    }

    private void insertStudent(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO ESTUDIANTES (usuario_id) VALUES (?)")) {
            statement.setLong(1, userId);
            statement.executeUpdate();
        }
    }

    private AuthUser map(ResultSet result) throws SQLException {
        return new AuthUser(
                result.getLong("id"),
                result.getString("nombre_completo"),
                result.getString("correo"),
                result.getString("contrasena_hash"),
                result.getString("estado"),
                Role.valueOf(result.getString("rol"))
        );
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
