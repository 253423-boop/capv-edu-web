package com.capvedu.dto;

public record AvailabilityRequest(
        String fechaInicio,
        String fechaFin,
        Long docenteId
) {}