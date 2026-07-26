package com.capvedu.service.rules;

import com.capvedu.exception.ApiException;
import io.javalin.http.HttpStatus;

import java.time.Instant;

public final class ReservationRules {
    private ReservationRules() {}

    public static void validateCanReserve(
            boolean hasActivePackage,
            int remainingSessions,
            boolean availabilityFree,
            Instant startsAt
    ) {
        if (!hasActivePackage) {
            throw new ApiException(HttpStatus.CONFLICT, "PAQUETE_NO_ACTIVO", "Necesitas un paquete activo para reservar.");
        }
        if (remainingSessions < 1) {
            throw new ApiException(HttpStatus.CONFLICT, "SIN_SESIONES_DISPONIBLES", "No tienes sesiones disponibles.");
        }
        if (!availabilityFree) {
            throw new ApiException(HttpStatus.CONFLICT, "DISPONIBILIDAD_OCUPADA", "El horario ya no está disponible.");
        }
        if (startsAt == null || !startsAt.isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "HORARIO_NO_FUTURO", "Solo pueden reservarse horarios futuros.");
        }
    }

    public static boolean overlaps(Instant startA, Instant endA, Instant startB, Instant endB) {
        return startA.isBefore(endB) && startB.isBefore(endA);
    }
}
