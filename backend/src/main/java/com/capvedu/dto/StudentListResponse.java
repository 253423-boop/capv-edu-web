package com.capvedu.dto;

public record StudentListResponse(
        long id,
        String nombreCompleto,
        String correo,
        String estado,
        boolean paqueteActivo,
        int sesionesDisponibles,
        int sesionesTotales
) {}
