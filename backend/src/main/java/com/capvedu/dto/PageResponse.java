package com.capvedu.dto;

import java.util.List;

public record PageResponse<T>(
        List<T> items,
        int page,
        int pageSize,
        long totalItems,
        int totalPages
) {
    public PageResponse {
        items = List.copyOf(items);
        if (page < 1 || pageSize < 1 || totalItems < 0 || totalPages < 0) {
            throw new IllegalArgumentException("La paginación contiene valores inválidos");
        }
    }
}
