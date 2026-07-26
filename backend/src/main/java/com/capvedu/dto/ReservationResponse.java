package com.capvedu.dto;

import java.time.Instant;

public record ReservationResponse(
        long id,
        long disponibilidadId,
        long estudianteId,
        String estudianteNombre,
        long docenteId,
        String docenteNombre,
        long paqueteId,
        String paqueteNombre,
        long materiaId,
        String materiaNombre,
        long nivelId,
        String nivelNombre,
        Instant fechaInicio,
        Instant fechaFin,
        Instant inicioReal,
        Instant finReal,
        String urlSesion,
        String estado,
        Instant creadoEn,
        Instant actualizadoEn
) {}
