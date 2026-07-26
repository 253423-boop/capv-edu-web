package com.capvedu.repository;

import com.capvedu.model.AuthUser;
import com.capvedu.model.Role;
import com.capvedu.security.PasswordService;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemorySecurityRepository implements UserRepository, RefreshTokenRepository, PasswordResetTokenRepository {
    private final AtomicLong userSequence = new AtomicLong(0);
    private final AtomicLong resetSequence = new AtomicLong(0);
    private final Map<Long, AuthUser> usersById = new ConcurrentHashMap<>();
    private final Map<String, Long> userIdsByEmail = new ConcurrentHashMap<>();
    private final Map<String, RefreshTokenRecord> refreshTokens = new ConcurrentHashMap<>();
    private final Map<Long, PasswordResetTokenRecord> passwordResetTokens = new ConcurrentHashMap<>();

    public InMemorySecurityRepository(PasswordService passwordService, boolean seedDemoUsers) {
        if (seedDemoUsers) {
            addSeedUser("Ana Administradora", "admin@capvedu.local", "DemoAdmin123!", Role.ADMINISTRADOR, passwordService);
            addSeedUser("Mario Docente", "docente@capvedu.local", "DemoDocente123!", Role.DOCENTE, passwordService);
            addSeedUser("Elena Estudiante", "estudiante@capvedu.local", "DemoEstudiante123!", Role.ESTUDIANTE, passwordService);
        }
    }

    @Override
    public Optional<AuthUser> findByNormalizedEmail(String email) {
        Long id = userIdsByEmail.get(normalize(email));
        return id == null ? Optional.empty() : Optional.ofNullable(usersById.get(id));
    }

    @Override
    public Optional<AuthUser> findById(long id) {
        return Optional.ofNullable(usersById.get(id));
    }

    @Override
    public AuthUser createStudent(String name, String email, String passwordHash) {
        String normalized = normalize(email);
        if (userIdsByEmail.containsKey(normalized)) {
            throw new DuplicateEmailException(email);
        }
        long id = userSequence.incrementAndGet();
        AuthUser user = new AuthUser(id, name.trim(), email.trim(), passwordHash, "activo", Role.ESTUDIANTE);
        Long existing = userIdsByEmail.putIfAbsent(normalized, id);
        if (existing != null) {
            throw new DuplicateEmailException(email);
        }
        usersById.put(id, user);
        return user;
    }

    @Override
    public AuthUser updateProfileName(long id, String name) {
        return usersById.compute(id, (key, current) -> {
            if (current == null) {
                return null;
            }
            return new AuthUser(
                    current.id(),
                    name.trim(),
                    current.correo(),
                    current.contrasenaHash(),
                    current.estado(),
                    current.rol()
            );
        });
    }

    @Override
    public List<AuthUser> listByRole(Role role, String nombre, String correo, String estado, int page, int pageSize) {
        return usersById.values().stream()
                .filter(u -> u.rol() == role)
                .filter(u -> nombre == null || nombre.isBlank() || containsIgnoreCase(u.nombreCompleto(), nombre))
                .filter(u -> correo == null || correo.isBlank() || containsIgnoreCase(u.correo(), correo))
                .filter(u -> estado == null || estado.isBlank() || u.estado().equalsIgnoreCase(estado.trim()))
                .sorted(Comparator.comparing(AuthUser::nombreCompleto))
                .skip((long) (page - 1) * pageSize)
                .limit(pageSize)
                .toList();
    }

    @Override
    public int countByRole(Role role, String nombre, String correo, String estado) {
        return (int) usersById.values().stream()
                .filter(u -> u.rol() == role)
                .filter(u -> nombre == null || nombre.isBlank() || containsIgnoreCase(u.nombreCompleto(), nombre))
                .filter(u -> correo == null || correo.isBlank() || containsIgnoreCase(u.correo(), correo))
                .filter(u -> estado == null || estado.isBlank() || u.estado().equalsIgnoreCase(estado.trim()))
                .count();
    }

    @Override
    public AuthUser createUser(String name, String email, String passwordHash, Role role) {
        String normalized = normalize(email);
        if (userIdsByEmail.containsKey(normalized)) {
            throw new DuplicateEmailException(email);
        }
        long id = userSequence.incrementAndGet();
        AuthUser user = new AuthUser(id, name.trim(), email.trim(), passwordHash, "activo", role);
        Long existing = userIdsByEmail.putIfAbsent(normalized, id);
        if (existing != null) {
            throw new DuplicateEmailException(email);
        }
        usersById.put(id, user);
        return user;
    }

    @Override
    public AuthUser updateStatus(long id, String newEstado) {
        return usersById.compute(id, (key, current) -> {
            if (current == null) {
                return null;
            }
            return new AuthUser(
                    current.id(),
                    current.nombreCompleto(),
                    current.correo(),
                    current.contrasenaHash(),
                    newEstado.trim().toLowerCase(Locale.ROOT),
                    current.rol()
            );
        });
    }

    @Override
    public boolean softDelete(long id) {
        AuthUser before = usersById.get(id);
        if (before == null) {
            return false;
        }
        usersById.put(id, new AuthUser(
                before.id(),
                before.nombreCompleto(),
                before.correo(),
                before.contrasenaHash(),
                "inactivo",
                before.rol()
        ));
        return true;
    }

    @Override
    public void save(long userId, String tokenHash, Instant expiresAt, String ipAddress, String userAgent) {
        refreshTokens.put(tokenHash, new RefreshTokenRecord(userId, expiresAt, null));
    }

    @Override
    public boolean isActive(String tokenHash, Instant now) {
        RefreshTokenRecord token = refreshTokens.get(tokenHash);
        return token != null && token.revokedAt() == null && token.expiresAt().isAfter(now);
    }

    @Override
    public void revoke(String tokenHash, Instant revokedAt) {
        refreshTokens.computeIfPresent(tokenHash, (hash, current) ->
                new RefreshTokenRecord(current.userId(), current.expiresAt(), revokedAt));
    }

    @Override
    public void revokeAllForUser(long userId, Instant revokedAt) {
        refreshTokens.replaceAll((hash, current) -> current.userId() == userId && current.revokedAt() == null
                ? new RefreshTokenRecord(current.userId(), current.expiresAt(), revokedAt)
                : current);
    }

    @Override
    public void save(long userId, String tokenHash, Instant expiresAt) {
        passwordResetTokens.put(resetSequence.incrementAndGet(), new PasswordResetTokenRecord(userId, tokenHash, expiresAt));
    }

    private void addSeedUser(String name, String email, String password, Role role, PasswordService passwordService) {
        long id = userSequence.incrementAndGet();
        AuthUser user = new AuthUser(id, name, email, passwordService.hash(password), "activo", role);
        usersById.put(id, user);
        userIdsByEmail.put(normalize(email), id);
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private boolean containsIgnoreCase(String value, String fragment) {
        return value != null && fragment != null
                && value.toLowerCase(Locale.ROOT).contains(fragment.trim().toLowerCase(Locale.ROOT));
    }

    private record RefreshTokenRecord(long userId, Instant expiresAt, Instant revokedAt) {}

    private record PasswordResetTokenRecord(long userId, String tokenHash, Instant expiresAt) {}
}
