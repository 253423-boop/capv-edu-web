package com.capvedu.service.rules;

import com.capvedu.exception.ApiException;
import io.javalin.http.HttpStatus;

public final class SessionRules {
    private SessionRules() {}

    public static void validateStart(String reservationStatus, boolean alreadyStarted) {
        if (!"confirmada".equals(reservationStatus)) {
            throw new ApiException(HttpStatus.CONFLICT, "CLASE_NO_CONFIRMADA", "La clase solo puede iniciar cuando esta confirmada.");
        }
        if (alreadyStarted) {
            throw new ApiException(HttpStatus.CONFLICT, "CLASE_YA_INICIADA", "La clase ya fue iniciada.");
        }
    }

    public static void validateFinish(String reservationStatus) {
        if (!"en_curso".equals(reservationStatus)) {
            throw new ApiException(HttpStatus.CONFLICT, "CLASE_NO_EN_CURSO", "La clase solo puede finalizar si está en curso.");
        }
    }
}
