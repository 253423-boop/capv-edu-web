package com.capvedu.dto;

public record ReceiptFileContent(
        String mimeType,
        byte[] content
) {}
