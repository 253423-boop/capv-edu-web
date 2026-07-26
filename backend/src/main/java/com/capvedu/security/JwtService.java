package com.capvedu.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.interfaces.JWTVerifier;
import com.capvedu.exception.ApiException;
import com.capvedu.model.Role;
import com.capvedu.model.UserPrincipal;
import io.javalin.http.HttpStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

public final class JwtService {
    private final String issuer;
    private final Duration accessDuration;
    private final Duration refreshDuration;
    private final Algorithm algorithm;
    private final JWTVerifier verifier;

    public JwtService(String secret, String issuer, Duration accessDuration, Duration refreshDuration) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("JWT_SECRET debe contener al menos 32 caracteres");
        }
        this.issuer = issuer;
        this.accessDuration = accessDuration;
        this.refreshDuration = refreshDuration;
        this.algorithm = Algorithm.HMAC256(secret);
        this.verifier = JWT.require(algorithm).withIssuer(issuer).build();
    }

    public TokenPair issue(UserPrincipal principal) {
        Instant now = Instant.now();
        String access = build(principal, "access", now, now.plus(accessDuration));
        String refresh = build(principal, "refresh", now, now.plus(refreshDuration));
        return new TokenPair(access, accessDuration.toSeconds(), refresh);
    }

    public UserPrincipal verifyAccess(String token) {
        DecodedJWT jwt = verify(token, "access");
        return principal(jwt);
    }

    public UserPrincipal verifyRefresh(String token) {
        DecodedJWT jwt = verify(token, "refresh");
        return principal(jwt);
    }

    private String build(UserPrincipal principal, String type, Instant issuedAt, Instant expiresAt) {
        return JWT.create()
                .withIssuer(issuer)
                .withJWTId(UUID.randomUUID().toString())
                .withSubject(String.valueOf(principal.userId()))
                .withClaim("email", principal.email())
                .withClaim("nombre", principal.displayName())
                .withClaim("rol", principal.role().name())
                .withClaim("tipo", type)
                .withIssuedAt(Date.from(issuedAt))
                .withExpiresAt(Date.from(expiresAt))
                .sign(algorithm);
    }

    private DecodedJWT verify(String token, String expectedType) {
        try {
            DecodedJWT jwt = verifier.verify(token);
            if (!expectedType.equals(jwt.getClaim("tipo").asString())) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_INVALIDO", "El token no es del tipo esperado.");
            }
            return jwt;
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_INVALIDO", "El token es inválido o expiró.");
        }
    }

    private UserPrincipal principal(DecodedJWT jwt) {
        try {
            return new UserPrincipal(
                    Long.parseLong(jwt.getSubject()),
                    jwt.getClaim("email").asString(),
                    jwt.getClaim("nombre").asString(),
                    Role.valueOf(jwt.getClaim("rol").asString())
            );
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_INVALIDO", "El token no contiene una identidad válida.");
        }
    }
}
