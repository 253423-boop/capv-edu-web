package com.capvedu.dto;

import java.util.List;

public record TeacherListResponse(
        long id,
        long usuarioId,
        String nombreCompleto,
        String correo,
        String estado,
        double promedioCalificacion,
        long numeroCalificaciones,
        List<TeachingAssignment> materias
) {}
