package com.capvedu.dto;

import java.util.List;

public record UpdateTeacherRequest(
        String nombreCompleto,
        List<SubjectLevelAssignment> asignaciones
) {}
