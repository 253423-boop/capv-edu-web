package com.capvedu.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;

public record ApiResponse<T>(
        boolean success,
        String code,
        String message,
        T data,
        Map<String, Object> errors,
        String requestId,
        Instant timestamp
) {
    public static <T> ApiResponse<T> ok(String code, String message, T data, String requestId) {
        return new ApiResponse<>(true, code, message, data, Map.of(), requestId, Instant.now());
    }

    public static ApiResponse<Void> error(
            String code,
            String message,
            Map<String, Object> errors,
            String requestId
    ) {
        return new ApiResponse<>(false, code, message, null, errors, requestId, Instant.now());
    }

    @JsonProperty("error")
    public Map<String, Object> getErrorEnvelope() {
        if (success) return null;
        return Map.of("code", code, "message", message, "fields", errors);
    }
}
