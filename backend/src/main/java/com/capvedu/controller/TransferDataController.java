package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.TransferDataRequest;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.service.TransferDataService;
import com.capvedu.util.RequestValidator;
import io.javalin.http.HttpStatus;

import io.javalin.http.Context;

public final class TransferDataController {
    private final TransferDataService service;

    public TransferDataController(TransferDataService service) {
        this.service = service;
    }

    public void getActive(Context context) {
        context.json(ApiResponse.ok(
                "DATOS_TRANSFERENCIA_OBTENIDOS",
                "Datos de transferencia obtenidos.",
                service.getActive(),
                ErrorHandler.requestId(context)
        ));
    }

    public void save(Context context) {
        TransferDataRequest request = context.bodyAsClass(TransferDataRequest.class);
        new RequestValidator()
                .required("banco", request.banco())
                .required("titular", request.titular())
                .required("cuenta", request.cuenta())
                .required("clabe", request.clabe())
                .validate();
        context.json(ApiResponse.ok(
                "DATOS_TRANSFERENCIA_ACTUALIZADOS",
                "Datos de transferencia actualizados.",
                service.save(request),
                ErrorHandler.requestId(context)
        ));
    }
}
