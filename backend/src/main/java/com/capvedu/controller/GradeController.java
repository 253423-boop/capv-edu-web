package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.GradeRequest;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.GradeService;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

public final class GradeController {
    private final GradeService service;

    public GradeController(GradeService service) {
        this.service = service;
    }

    public void listAll(Context context) {
        context.json(ApiResponse.ok(
                "CALIFICACIONES_LISTADAS",
                "Calificaciones obtenidas.",
                service.listAll(),
                ErrorHandler.requestId(context)
        ));
    }

    public void listMine(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "MIS_CALIFICACIONES",
                "Mis calificaciones obtenidas.",
                service.listMine(principal.userId(), principal.role().name()),
                ErrorHandler.requestId(context)
        ));
    }

    public void create(Context context) {
        GradeRequest request = context.bodyAsClass(GradeRequest.class);
        if (request.estrellas() < 1 || request.estrellas() > 5) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    java.util.Map.of("estrellas", "Debe estar entre 1 y 5")
            );
        }
        UserPrincipal principal = context.attribute("principal");
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "CALIFICACION_CREADA",
                "Calificación registrada.",
                service.rate(principal.userId(), request),
                ErrorHandler.requestId(context)
        ));
    }
}