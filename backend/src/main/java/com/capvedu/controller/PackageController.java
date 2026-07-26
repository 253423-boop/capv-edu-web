package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.CreatePackageRequest;
import com.capvedu.dto.PackageStatusRequest;
import com.capvedu.dto.UpdatePackageRequest;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.PackageService;
import com.capvedu.util.RequestValidator;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.Map;

public final class PackageController {
    private final PackageService service;

    public PackageController(PackageService service) {
        this.service = service;
    }

    public void listPackages(Context context) {
        boolean soloActivos = Boolean.parseBoolean(context.queryParam("activos"));
        context.json(ApiResponse.ok(
                "PAQUETES_LISTADOS",
                "Paquetes obtenidos.",
                service.listPackages(soloActivos),
                ErrorHandler.requestId(context)
        ));
    }

    public void createPackage(Context context) {
        CreatePackageRequest request = context.bodyAsClass(CreatePackageRequest.class);
        new RequestValidator()
                .required("nombre", request.nombre())
                .minLength("nombre", request.nombre(), 2)
                .validate();
        if (request.precio() <= 0) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("precio", "Debe ser mayor a cero")
            );
        }
        if (request.sesiones() <= 0) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("sesiones", "Debe ser mayor a cero")
            );
        }
        if (request.duracionDias() <= 0) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("duracionDias", "Debe ser mayor a cero")
            );
        }
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "PAQUETE_CREADO",
                "Paquete creado correctamente.",
                service.createPackage(request),
                ErrorHandler.requestId(context)
        ));
    }

    public void updatePackage(Context context) {
        long id = pathId(context);
        UpdatePackageRequest request = context.bodyAsClass(UpdatePackageRequest.class);
        validateUpdate(request);
        context.json(ApiResponse.ok(
                "PAQUETE_ACTUALIZADO",
                "Paquete actualizado correctamente.",
                service.updatePackage(id, request),
                ErrorHandler.requestId(context)
        ));
    }

    private void validateUpdate(UpdatePackageRequest request) {
        if (request.nombre() != null) {
            new RequestValidator()
                    .required("nombre", request.nombre())
                    .minLength("nombre", request.nombre(), 2)
                    .validate();
        }
        validatePositive("precio", request.precio());
        validatePositive("sesiones", request.sesiones());
        validatePositive("duracionDias", request.duracionDias());
    }

    private void validatePositive(String field, Number value) {
        if (value != null && value.doubleValue() <= 0) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of(field, "Debe ser mayor a cero")
            );
        }
    }

    public void updatePackageStatus(Context context) {
        long id = pathId(context);
        PackageStatusRequest request = context.bodyAsClass(PackageStatusRequest.class);
        context.json(ApiResponse.ok(
                "PAQUETE_ESTADO_ACTUALIZADO",
                request.activo() ? "Paquete activado." : "Paquete desactivado.",
                service.updatePackageStatus(id, request.activo()),
                ErrorHandler.requestId(context)
        ));
    }

    public void deletePackage(Context context) {
        long id = pathId(context);
        service.deletePackage(id);
        context.status(HttpStatus.NO_CONTENT);
    }

    public void selectPackage(Context context) {
        long paqueteId = pathId(context);
        UserPrincipal principal = context.attribute("principal");
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "COMPRA_INICIADA",
                "Compra pendiente creada.",
                service.selectPackage(principal.userId(), paqueteId),
                ErrorHandler.requestId(context)
        ));
    }

    public void selectPackageByBody(Context context) {
        var body = context.bodyAsClass(java.util.Map.class);
        Object raw = body.get("paqueteId");
        if (raw == null) {
            throw new com.capvedu.exception.ApiException(
                    io.javalin.http.HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("paqueteId", "Campo obligatorio")
            );
        }
        long paqueteId = ((Number) raw).longValue();
        UserPrincipal principal = context.attribute("principal");
        context.status(io.javalin.http.HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "COMPRA_INICIADA",
                "Compra pendiente creada.",
                service.selectPackage(principal.userId(), paqueteId),
                ErrorHandler.requestId(context)
        ));
    }

    public void currentPurchase(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "COMPRA_ACTUAL_OBTENIDA",
                "Compra actual obtenida.",
                service.findCurrentPurchaseByStudent(principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void listPurchases(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "COMPRAS_LISTADAS",
                "Compras obtenidas.",
                service.listPurchasesByStudent(principal.userId()),
                ErrorHandler.requestId(context)
        ));
    }

    public void listMyReceipts(Context context) {
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "COMPROBANTES_LISTADOS",
                "Comprobantes obtenidos.",
                service.listReceiptsByStudent(principal.userId()),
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
}
