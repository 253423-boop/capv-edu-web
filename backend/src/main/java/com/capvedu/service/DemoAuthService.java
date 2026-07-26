package com.capvedu.service;

import com.capvedu.dto.TokenResponse;
import com.capvedu.exception.ApiException;
import com.capvedu.model.Role;
import com.capvedu.model.UserPrincipal;
import com.capvedu.security.JwtService;
import com.capvedu.security.PasswordService;
import com.capvedu.security.TokenPair;
import io.javalin.http.HttpStatus;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class DemoAuthService {
    private final boolean enabled;
    private final JwtService jwtService;
    private final PasswordService passwordService;
    private final Map<String, DemoUser> users = new HashMap<>();

    public DemoAuthService(boolean enabled, PasswordService passwordService, JwtService jwtService) {
        this.enabled = enabled;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
        if (enabled) {
            add(1, "admin@capvedu.local", "Ana Administradora", Role.ADMINISTRADOR, "DemoAdmin123!");
            add(2, "docente@capvedu.local", "Mario Docente", Role.DOCENTE, "DemoDocente123!");
            add(3, "estudiante@capvedu.local", "Elena Estudiante", Role.ESTUDIANTE, "DemoEstudiante123!");
        }
    }

    public TokenResponse login(String email, String password) {
        ensureEnabled();
        DemoUser user = users.get(normalize(email));
        if (user == null || !passwordService.matches(password, user.passwordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS", "Correo o contraseña incorrectos.");
        }
        TokenPair tokens = jwtService.issue(user.principal());
        return response(tokens, user.principal());
    }

    public TokenResponse refresh(String refreshToken) {
        UserPrincipal principal = jwtService.verifyRefresh(refreshToken);
        TokenPair tokens = jwtService.issue(principal);
        return response(tokens, principal);
    }

    public UserPrincipal registerStudent(String name, String email, String password) {
        ensureEnabled();
        String normalized = normalize(email);
        if (users.containsKey(normalized)) {
            throw new ApiException(HttpStatus.CONFLICT, "CORREO_YA_REGISTRADO", "El correo ya está registrado.");
        }
        UserPrincipal principal = new UserPrincipal(users.size() + 1L, normalized, name.trim(), Role.ESTUDIANTE);
        users.put(normalized, new DemoUser(principal, passwordService.hash(password)));
        return principal;
    }

    public void requestPasswordRecovery(String email) {
        ensureEnabled();
        // La respuesta es neutra para no revelar si el correo existe.
    }

    private TokenResponse response(TokenPair tokens, UserPrincipal principal) {
        return new TokenResponse(
                "Bearer",
                tokens.accessToken(),
                tokens.accessExpiresInSeconds(),
                tokens.refreshToken(),
                principal
        );
    }

    private void add(long id, String email, String name, Role role, String password) {
        UserPrincipal principal = new UserPrincipal(id, email, name, role);
        users.put(normalize(email), new DemoUser(principal, passwordService.hash(password)));
    }

    private void ensureEnabled() {
        if (!enabled) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AUTENTICACION_DEMO_DESACTIVADA",
                    "La autenticación demostrativa está desactivada; conecta AuthRepository con MySQL."
            );
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private record DemoUser(UserPrincipal principal, String passwordHash) {}
}
