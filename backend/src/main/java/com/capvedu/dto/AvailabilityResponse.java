package com.capvedu.dto;

import java.time.Instant;

public record AvailabilityResponse(
        long id,
        long docenteId,
        String docenteNombre,
        Instant fechaInicio,
        Instant fechaFin,
        boolean libre
) {}