package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.UpdateUserStatusRequest;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.service.UserStatusService;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.Map;

public final class UserAdminController {
    private final UserStatusService service;

    public UserAdminController(UserStatusService service) {
        this.service = service;
    }

    public void updateStatus(Context context) {
        long id = pathId(context);
        UpdateUserStatusRequest request = context.bodyAsClass(UpdateUserStatusRequest.class);
        service.updateStatus(id, request.estado());
        context.json(ApiResponse.ok(
                "ESTADO_ACTUALIZADO",
                "Estado de la cuenta actualizado.",
                Map.of("id", id, "estado", request.estado()),
                ErrorHandler.requestId(context)
        ));
    }

    public void softDelete(Context context) {
        long id = pathId(context);
        service.softDelete(id);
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
                    Map.of("id", "Debe ser numérico")
            );
        }
    }
}
