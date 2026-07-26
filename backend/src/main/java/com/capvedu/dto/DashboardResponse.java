package com.capvedu.dto;

public record DashboardResponse(
        long estudiantes,
        long docentes,
        long paquetes,
        long sesiones,
        long comprobantesEnRevision,
        long niveles,
        long materias
) {}
