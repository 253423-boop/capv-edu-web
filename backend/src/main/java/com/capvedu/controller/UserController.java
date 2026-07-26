package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.UpdateProfileRequest;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.AuthService;
import com.capvedu.util.RequestValidator;
import io.javalin.http.Context;

public final class UserController {
    private final AuthService service;

    public UserController(AuthService service) {
        this.service = service;
    }

    public void me(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "PERFIL_OBTENIDO",
                "Perfil autenticado obtenido.",
                service.profile(principal),
                ErrorHandler.requestId(context)
        ));
    }

    public void updateMe(Context context) {
        UpdateProfileRequest request = context.bodyAsClass(UpdateProfileRequest.class);
        new RequestValidator()
                .required("nombreCompleto", request.nombreCompleto())
                .minLength("nombreCompleto", request.nombreCompleto(), 3)
                .validate();

        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "PERFIL_ACTUALIZADO",
                "Perfil actualizado correctamente.",
                service.updateProfile(principal, request.nombreCompleto()),
                ErrorHandler.requestId(context)
        ));
    }
}
