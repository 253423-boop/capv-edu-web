package com.capvedu.dto;

public record TransferDataRequest(
        String banco,
        String titular,
        String cuenta,
        String clabe
) {}
