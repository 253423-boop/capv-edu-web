package com.capvedu.middleware;

import com.capvedu.exception.ApiException;
import com.capvedu.model.Role;
import com.capvedu.model.UserPrincipal;
import com.capvedu.security.JwtService;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.Set;

public final class AuthMiddleware {
    private AuthMiddleware() {}

    public static UserPrincipal requireUser(Context context, JwtService jwtService) {
        String authorization = context.header("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_REQUERIDO", "Envía un token Bearer válido.");
        }
        UserPrincipal principal = jwtService.verifyAccess(authorization.substring(7).trim());
        context.attribute("principal", principal);
        return principal;
    }

    public static UserPrincipal requireRole(Context context, JwtService jwtService, Role... roles) {
        UserPrincipal principal = requireUser(context, jwtService);
        if (!Set.of(roles).contains(principal.role())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "Tu rol no tiene permiso para esta operación.");
        }
        return principal;
    }
}
