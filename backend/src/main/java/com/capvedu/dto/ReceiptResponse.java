package com.capvedu.dto;

import java.time.Instant;

public record ReceiptResponse(
        long id,
        long compraId,
        String archivoNombre,
        String mimeType,
        long tamanoBytes,
        String estado,
        String motivoRechazo,
        Instant creadoEn,
        String estudianteNombre
) {}
