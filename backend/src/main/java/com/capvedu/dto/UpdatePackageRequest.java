package com.capvedu.dto;

public record UpdatePackageRequest(
        String nombre,
        String descripcion,
        Double precio,
        Integer sesiones,
        Integer duracionDias
) {}
