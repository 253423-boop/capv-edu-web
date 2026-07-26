package com.capvedu.dto;

import java.util.List;

public record TeacherDetailResponse(
        long id,
        String nombreCompleto,
        String correo,
        String estado,
        double promedioCalificacion,
        long numeroCalificaciones,
        List<TeachingAssignment> materias,
        String contrasenaTemporal
) {
    public TeacherDetailResponse(
            long id, String nombreCompleto, String correo, String estado,
            double promedioCalificacion, long numeroCalificaciones,
            List<TeachingAssignment> materias
    ) {
        this(id, nombreCompleto, correo, estado, promedioCalificacion, numeroCalificaciones, materias, null);
    }
}
