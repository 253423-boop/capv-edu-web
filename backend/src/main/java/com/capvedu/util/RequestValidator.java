package com.capvedu.util;

import com.capvedu.exception.ApiException;
import io.javalin.http.HttpStatus;

import java.util.LinkedHashMap;
import java.util.Map;

public final class RequestValidator {
    private final Map<String, Object> errors = new LinkedHashMap<>();

    public RequestValidator required(String field, String value) {
        if (value == null || value.isBlank()) {
            errors.put(field, "Campo obligatorio");
        }
        return this;
    }

    public RequestValidator email(String field, String value) {
        if (value != null && !value.isBlank() && !EmailValidator.isValid(value)) {
            errors.put(field, "Correo electrónico inválido");
        }
        return this;
    }

    public RequestValidator minLength(String field, String value, int minimum) {
        if (value != null && !value.isBlank() && value.length() < minimum) {
            errors.put(field, "Debe contener al menos " + minimum + " caracteres");
        }
        return this;
    }

    public void validate() {
        if (!errors.isEmpty()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    errors
            );
        }
    }
}
