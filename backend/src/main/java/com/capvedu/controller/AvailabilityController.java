package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.AvailabilityRequest;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.AvailabilityService;
import com.capvedu.util.RequestValidator;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.time.Instant;
import java.time.format.DateTimeParseException;

public final class AvailabilityController {
    private final AvailabilityService service;

    public AvailabilityController(AvailabilityService service) {
        this.service = service;
    }

    public void listFree(Context context) {
        Long nivelId = paramLong(context.queryParam("nivelId"));
        Long materiaId = paramLong(context.queryParam("materiaId"));
        Long docenteId = paramLong(context.queryParam("docenteId"));
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        context.json(ApiResponse.ok(
                "DISPONIBILIDADES_LISTADAS",
                "Bloques libres obtenidos.",
                service.searchFree(nivelId, materiaId, docenteId, desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    public void create(Context context) {
        AvailabilityRequest request = context.bodyAsClass(AvailabilityRequest.class);
        new RequestValidator()
                .required("fechaInicio", request.fechaInicio())
                .required("fechaFin", request.fechaFin())
                .validate();
        UserPrincipal principal = context.attribute("principal");
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "DISPONIBILIDAD_CREADA",
                "Disponibilidad creada.",
                service.create(request, principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void delete(Context context) {
        long id = pathId(context);
        UserPrincipal principal = context.attribute("principal");
        service.delete(id, principal.userId(), principal.role());
        context.status(HttpStatus.NO_CONTENT);
    }

    public void listMyAvailabilities(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "MIS_DISPONIBILIDADES",
                "Mis disponibilidades obtenidas.",
                service.findByDocente(principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void createMyAvailability(Context context) {
        AvailabilityRequest request = context.bodyAsClass(AvailabilityRequest.class);
        new RequestValidator()
                .required("fechaInicio", request.fechaInicio())
                .required("fechaFin", request.fechaFin())
                .validate();
        UserPrincipal principal = context.attribute("principal");
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "DISPONIBILIDAD_CREADA",
                "Disponibilidad creada.",
                service.create(request, principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void deleteMyAvailability(Context context) {
        long id = pathId(context);
        UserPrincipal principal = context.attribute("principal");
        service.delete(id, principal.userId(), principal.role());
        context.status(HttpStatus.NO_CONTENT);
    }

    private long pathId(Context context) {
        try {
            return Long.parseLong(context.pathParam("id"));
        } catch (NumberFormatException exception) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Identificador inválido.",
                    java.util.Map.of("id", "Debe ser numérico")
            );
        }
    }

    private Long paramLong(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Instant paramInstant(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}