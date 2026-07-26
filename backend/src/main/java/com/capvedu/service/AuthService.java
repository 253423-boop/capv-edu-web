package com.capvedu.service;

import com.capvedu.dto.TokenResponse;
import com.capvedu.dto.UserProfileResponse;
import com.capvedu.exception.ApiException;
import com.capvedu.model.AuthUser;
import com.capvedu.model.Role;
import com.capvedu.model.UserPrincipal;
import com.capvedu.repository.DuplicateEmailException;
import com.capvedu.repository.PasswordResetTokenRepository;
import com.capvedu.repository.RefreshTokenRepository;
import com.capvedu.repository.UserRepository;
import com.capvedu.security.JwtService;
import com.capvedu.security.PasswordService;
import com.capvedu.security.TokenHash;
import com.capvedu.security.TokenPair;
import io.javalin.http.HttpStatus;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

public final class AuthService {
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordResetTokenRepository passwordResetTokens;
    private final PasswordService passwordService;
    private final JwtService jwtService;
    private final Duration refreshDuration;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository users,
            RefreshTokenRepository refreshTokens,
            PasswordResetTokenRepository passwordResetTokens,
            PasswordService passwordService,
            JwtService jwtService,
            Duration refreshDuration
    ) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordResetTokens = passwordResetTokens;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
        this.refreshDuration = refreshDuration;
    }

    public TokenResponse login(String email, String password, String ipAddress, String userAgent) {
        AuthUser user = users.findByNormalizedEmail(email)
                .orElseThrow(() -> invalidCredentials());
        if (!user.active()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CUENTA_INACTIVA", "La cuenta no está activa.");
        }
        if (!passwordService.matches(password, user.contrasenaHash())) {
            throw invalidCredentials();
        }
        return issue(user.principal(), ipAddress, userAgent);
    }

    public UserPrincipal registerStudent(String name, String email, String password) {
        if (users.findByNormalizedEmail(email).isPresent()) {
            throw duplicateEmail();
        }
        try {
            AuthUser user = users.createStudent(name, email, passwordService.hash(password));
            if (user.rol() != Role.ESTUDIANTE) {
                throw new ApiException(HttpStatus.CONFLICT, "ROL_INVALIDO", "El registro público solo permite estudiantes.");
            }
            return user.principal();
        } catch (DuplicateEmailException exception) {
            throw duplicateEmail();
        }
    }

    public void requestPasswordRecovery(String email) {
        users.findByNormalizedEmail(email)
                .filter(AuthUser::active)
                .ifPresent(user -> passwordResetTokens.save(
                        user.id(),
                        TokenHash.sha256(randomToken()),
                        Instant.now().plus(Duration.ofMinutes(30))
                ));
    }

    public TokenResponse refresh(String refreshToken, String ipAddress, String userAgent) {
        UserPrincipal principal = jwtService.verifyRefresh(refreshToken);
        String hash = TokenHash.sha256(refreshToken);
        Instant now = Instant.now();
        if (!refreshTokens.isActive(hash, now)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_INVALIDO", "El refresh token es inválido o fue revocado.");
        }
        AuthUser user = users.findById(principal.userId())
                .filter(AuthUser::active)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_INVALIDO", "La cuenta ya no está activa."));
        refreshTokens.revoke(hash, now);
        return issue(user.principal(), ipAddress, userAgent);
    }

    public void logout(UserPrincipal principal) {
        refreshTokens.revokeAllForUser(principal.userId(), Instant.now());
    }

    public UserProfileResponse profile(UserPrincipal principal) {
        AuthUser user = activeUser(principal.userId());
        return UserProfileResponse.from(user);
    }

    public UserProfileResponse updateProfile(UserPrincipal principal, String name) {
        activeUser(principal.userId());
        AuthUser updated = users.updateProfileName(principal.userId(), name);
        if (updated == null || !updated.active()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "El usuario no existe o fue dado de baja.");
        }
        return UserProfileResponse.from(updated);
    }

    private TokenResponse issue(UserPrincipal principal, String ipAddress, String userAgent) {
        TokenPair tokens = jwtService.issue(principal);
        refreshTokens.save(
                principal.userId(),
                TokenHash.sha256(tokens.refreshToken()),
                Instant.now().plus(refreshDuration),
                ipAddress,
                userAgent
        );
        return new TokenResponse("Bearer", tokens.accessToken(), tokens.accessExpiresInSeconds(), tokens.refreshToken(), principal);
    }

    private AuthUser activeUser(long userId) {
        return users.findById(userId)
                .filter(AuthUser::active)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_INVALIDO", "La cuenta ya no está activa."));
    }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS", "Correo o contraseña incorrectos.");
    }

    private ApiException duplicateEmail() {
        return new ApiException(HttpStatus.CONFLICT, "CORREO_YA_REGISTRADO", "El correo ya está registrado.");
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
