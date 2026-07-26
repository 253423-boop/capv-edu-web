package com.capvedu.exception;

import com.capvedu.dto.ApiResponse;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public final class ErrorHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ErrorHandler.class);

    private ErrorHandler() {}

    public static void handleApiException(ApiException exception, Context context) {
        context.status(exception.status());
        context.json(ApiResponse.error(
                exception.code(),
                exception.getMessage(),
                exception.errors(),
                requestId(context)
        ));
    }

    public static void handleUnexpected(Exception exception, Context context) {
        LOGGER.error("Error no controlado. requestId={}", requestId(context), exception);
        context.status(HttpStatus.INTERNAL_SERVER_ERROR);
        context.json(ApiResponse.error(
                "ERROR_INTERNO",
                "Ocurrió un error interno. Usa el identificador de solicitud para soporte.",
                Map.of(),
                requestId(context)
        ));
    }

    public static void handleNotFound(Context context) {
        context.status(HttpStatus.NOT_FOUND);
        context.json(ApiResponse.error(
                "RECURSO_NO_ENCONTRADO",
                "La ruta solicitada no existe.",
                Map.of("path", context.path()),
                requestId(context)
        ));
    }

    public static String requestId(Context context) {
        String value = context.attribute("requestId");
        return value == null ? "sin-request-id" : value;
    }
}
