package com.capvedu.dto;

import java.util.List;

public record CreateTeacherRequest(
        String nombreCompleto,
        String correo,
        String contrasena,
        List<SubjectLevelAssignment> asignaciones
) {}
