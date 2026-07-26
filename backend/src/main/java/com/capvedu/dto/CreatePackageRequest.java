package com.capvedu.dto;

public record CreatePackageRequest(
        String nombre,
        String descripcion,
        double precio,
        int sesiones,
        int duracionDias
) {}
