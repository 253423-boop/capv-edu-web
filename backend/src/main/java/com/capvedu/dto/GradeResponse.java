package com.capvedu.dto;

import java.time.Instant;

public record GradeResponse(
        long id,
        long claseId,
        long estudianteId,
        String estudianteNombre,
        int estrellas,
        String comentario,
        Instant creadoEn
) {}
