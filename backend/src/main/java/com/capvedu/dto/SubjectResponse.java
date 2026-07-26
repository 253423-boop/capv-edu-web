package com.capvedu.dto;

import java.util.List;

public record SubjectResponse(
        long id,
        String nombre,
        String descripcion,
        boolean activa,
        List<LevelResponse> niveles
) {}
