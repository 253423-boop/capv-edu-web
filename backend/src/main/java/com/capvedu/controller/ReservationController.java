package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.ReservationRequest;
import com.capvedu.dto.ReservationStatusRequest;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.ReservationService;
import com.capvedu.util.RequestValidator;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

public final class ReservationController {
    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    public void listAll(Context context) {
        context.json(ApiResponse.ok(
                "CLASES_LISTADAS",
                "Clases obtenidas.",
                service.listAll(),
                ErrorHandler.requestId(context)
        ));
    }

    public void listMine(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "MIS_CLASES",
                "Mis clases obtenidas.",
                service.listMine(principal.userId(), principal.role().name()),
                ErrorHandler.requestId(context)
        ));
    }

    public void create(Context context) {
        ReservationRequest request = context.bodyAsClass(ReservationRequest.class);
        if (request.disponibilidadId() <= 0) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    java.util.Map.of("disponibilidadId", "Debe ser un identificador válido")
            );
        }
        UserPrincipal principal = context.attribute("principal");
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "CLASE_CREADA",
                "Clase solicitada.",
                service.create(principal.userId(), request),
                ErrorHandler.requestId(context)
        ));
    }

    public void findById(Context context) {
        long id = pathId(context);
        context.json(ApiResponse.ok(
                "CLASE_OBTENIDA",
                "Clase obtenida.",
                service.findById(id),
                ErrorHandler.requestId(context)
        ));
    }

    public void updateStatus(Context context) {
        long id = pathId(context);
        ReservationStatusRequest request = context.bodyAsClass(ReservationStatusRequest.class);
        if (request.estado() == null || request.estado().isBlank()) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    java.util.Map.of("estado", "Campo obligatorio")
            );
        }
        UserPrincipal principal = context.attribute("principal");
        var reservation = service.findById(id);
        boolean ownsReservation = reservation.estudianteId() == principal.userId();
        boolean ownsDisponibilidad = reservation.docenteId() == principal.userId();
        context.json(ApiResponse.ok(
                "CLASE_ESTADO_ACTUALIZADO",
                "Estado de clase actualizado.",
                service.updateStatus(id, request.estado(), request.urlSesion(), principal.userId(), principal.role().name(), ownsReservation, ownsDisponibilidad),
                ErrorHandler.requestId(context)
        ));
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
}
