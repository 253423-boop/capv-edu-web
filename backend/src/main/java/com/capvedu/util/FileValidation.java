package com.capvedu.util;

import com.capvedu.exception.ApiException;
import io.javalin.http.HttpStatus;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class FileValidation {
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    private FileValidation() {}

    public static void validateReceipt(String filename, String contentType, long size, long maximumBytes) {
        String extension = extensionOf(filename);
        boolean validType = contentType != null && ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT));
        boolean validExtension = ALLOWED_EXTENSIONS.contains(extension);

        if (!validType || !validExtension) {
            throw new ApiException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "FORMATO_COMPROBANTE_INVALIDO",
                    "El comprobante debe ser JPG, JPEG o PNG.",
                    Map.of("filename", safe(filename), "contentType", safe(contentType))
            );
        }
        if (size <= 0 || size > maximumBytes) {
            throw new ApiException(
                    HttpStatus.CONTENT_TOO_LARGE,
                    "TAMANO_COMPROBANTE_INVALIDO",
                    "El comprobante no puede superar 5 MB.",
                    Map.of("size", size, "maximumBytes", maximumBytes)
            );
        }
    }

    static String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int index = filename.lastIndexOf('.');
        return index < 0 ? "" : filename.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
