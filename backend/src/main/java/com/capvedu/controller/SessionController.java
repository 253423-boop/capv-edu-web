package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.ReservationService;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.Map;

public final class SessionController {
    private final ReservationService service;

    public SessionController(ReservationService service) {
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

    public void start(Context context) {
        long reservaId = pathId(context);
        UserPrincipal principal = context.attribute("principal");
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "CLASE_INICIADA",
                "Clase iniciada.",
                service.start(reservaId, principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void finish(Context context) {
        long reservaId = pathId(context);
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "CLASE_FINALIZADA",
                "Clase finalizada.",
                service.finish(reservaId, principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void startByReserva(Context context) {
        long reservaId = pathReservaId(context);
        UserPrincipal principal = context.attribute("principal");
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "CLASE_INICIADA",
                "Clase iniciada.",
                service.start(reservaId, principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void finishByReserva(Context context) {
        long reservaId = pathReservaId(context);
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "CLASE_FINALIZADA",
                "Clase finalizada.",
                service.finish(reservaId, principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void currentClass(Context context) {
        UserPrincipal principal = context.attribute("principal");
        var result = service.currentClass(principal.userId());
        if (result == null) {
            context.status(HttpStatus.NO_CONTENT);
            return;
        }
        context.json(ApiResponse.ok(
                "CLASE_ACTUAL_OBTENIDA",
                "Clase actual obtenida.",
                result,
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
                    Map.of("id", "Debe ser numérico")
            );
        }
    }

    private long pathReservaId(Context context) {
        try {
            return Long.parseLong(context.pathParam("reservationId"));
        } catch (NumberFormatException exception) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Identificador inválido.",
                    Map.of("reservationId", "Debe ser numérico")
            );
        }
    }
}
