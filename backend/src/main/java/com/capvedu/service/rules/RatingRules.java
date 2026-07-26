package com.capvedu.service.rules;

import com.capvedu.exception.ApiException;
import io.javalin.http.HttpStatus;

public final class RatingRules {
    private RatingRules() {}

    public static void validate(boolean sessionCompleted, boolean alreadyRated, int stars) {
        if (!sessionCompleted) {
            throw new ApiException(HttpStatus.CONFLICT, "CLASE_NO_COMPLETADA", "Solo pueden calificarse clases completadas.");
        }
        if (alreadyRated) {
            throw new ApiException(HttpStatus.CONFLICT, "SESION_YA_CALIFICADA", "La sesión ya tiene una calificación.");
        }
        if (stars < 1 || stars > 5) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "CALIFICACION_INVALIDA", "La calificación debe estar entre 1 y 5.");
        }
    }
}
