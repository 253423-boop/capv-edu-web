package com.capvedu.dto;

public record PackageResponse(
        long id,
        String nombre,
        String descripcion,
        double precio,
        int sesiones,
        int duracionDias,
        boolean activo
) {}
