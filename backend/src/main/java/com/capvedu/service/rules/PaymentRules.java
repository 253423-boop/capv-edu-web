package com.capvedu.service.rules;

import com.capvedu.exception.ApiException;
import io.javalin.http.HttpStatus;

public final class PaymentRules {
    private PaymentRules() {}

    public static void validateReviewStatus(String currentStatus, String decision) {
        if (!"en_revision".equals(currentStatus) && !"pendiente".equals(currentStatus)) {
            throw new ApiException(HttpStatus.CONFLICT, "COMPROBANTE_NO_REVISABLE", "El comprobante ya fue resuelto.");
        }
        if (!"aprobado".equals(decision) && !"rechazado".equals(decision)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "DECISION_INVALIDA", "La decisión debe ser aprobado o rechazado.");
        }
    }
}
