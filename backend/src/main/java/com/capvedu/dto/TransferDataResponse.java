package com.capvedu.dto;

public record TransferDataResponse(
        long id,
        String banco,
        String titular,
        String cuenta,
        String clabe
) {}
