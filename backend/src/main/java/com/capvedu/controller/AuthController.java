package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.LoginRequest;
import com.capvedu.dto.RecoverPasswordRequest;
import com.capvedu.dto.RefreshTokenRequest;
import com.capvedu.dto.RegisterStudentRequest;
import com.capvedu.dto.TokenResponse;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.AuthService;
import com.capvedu.util.RequestValidator;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

public final class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    public void login(Context context) {
        LoginRequest request = context.bodyAsClass(LoginRequest.class);
        new RequestValidator()
                .required("correo", request.correo())
                .email("correo", request.correo())
                .required("contrasena", request.contrasena())
                .validate();

        TokenResponse response = service.login(
                request.correo(),
                request.contrasena(),
                context.ip(),
                context.userAgent()
        );
        context.json(ApiResponse.ok(
                "SESION_INICIADA",
                "Inicio de sesión correcto.",
                response,
                ErrorHandler.requestId(context)
        ));
    }

    public void registerStudent(Context context) {
        RegisterStudentRequest request = context.bodyAsClass(RegisterStudentRequest.class);
        new RequestValidator()
                .required("nombreCompleto", request.nombreCompleto())
                .required("correo", request.correo())
                .email("correo", request.correo())
                .required("contrasena", request.contrasena())
                .minLength("contrasena", request.contrasena(), 8)
                .validate();

        UserPrincipal principal = service.registerStudent(
                request.nombreCompleto(),
                request.correo(),
                request.contrasena()
        );
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "CUENTA_CREADA",
                "La cuenta de estudiante fue creada.",
                principal,
                ErrorHandler.requestId(context)
        ));
    }

    public void recoverPassword(Context context) {
        RecoverPasswordRequest request = context.bodyAsClass(RecoverPasswordRequest.class);
        new RequestValidator()
                .required("correo", request.correo())
                .email("correo", request.correo())
                .validate();
        service.requestPasswordRecovery(request.correo());
        context.status(HttpStatus.ACCEPTED);
        context.json(ApiResponse.ok(
                "RECUPERACION_SOLICITADA",
                "Si el correo existe, recibirá instrucciones para recuperar el acceso.",
                null,
                ErrorHandler.requestId(context)
        ));
    }

    public void refresh(Context context) {
        RefreshTokenRequest request = context.bodyAsClass(RefreshTokenRequest.class);
        new RequestValidator()
                .required("refreshToken", request.refreshToken())
                .validate();
        context.json(ApiResponse.ok(
                "TOKEN_RENOVADO",
                "La sesión fue renovada.",
                service.refresh(request.refreshToken(), context.ip(), context.userAgent()),
                ErrorHandler.requestId(context)
        ));
    }

    public void logout(Context context) {
        UserPrincipal principal = context.attribute("principal");
        service.logout(principal);
        context.status(HttpStatus.NO_CONTENT);
    }
}
