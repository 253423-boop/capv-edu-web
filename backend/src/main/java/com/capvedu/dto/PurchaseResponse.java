package com.capvedu.dto;

import java.time.Instant;

public record PurchaseResponse(
        long id,
        long estudianteId,
        long paqueteId,
        String paqueteNombre,
        double precioSnapshot,
        int sesionesSnapshot,
        String estado,
        Instant creadoEn
) {}
