package com.capvedu.dto;

public record GradeRequest(
        long claseId,
        int estrellas,
        String comentario
) {}
