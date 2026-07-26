package com.capvedu.service;

import com.capvedu.exception.ApiException;
import com.capvedu.repository.UserRepository;
import io.javalin.http.HttpStatus;

import java.util.Map;

public final class UserStatusService {
    private final UserRepository userRepository;

    public UserStatusService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void updateStatus(long id, String newEstado) {
        if (newEstado == null || newEstado.isBlank()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("estado", "Campo obligatorio")
            );
        }
        String normalized = newEstado.trim().toLowerCase();
        if (!"activo".equals(normalized) && !"inactivo".equals(normalized)) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("estado", "Debe ser 'activo' o 'inactivo'")
            );
        }
        var result = userRepository.updateStatus(id, normalized);
        if (result == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Usuario no encontrado.");
        }
    }

    public void softDelete(long id) {
        if (!userRepository.softDelete(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Usuario no encontrado.");
        }
    }
}
