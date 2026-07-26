package com.capvedu.dto;

import com.capvedu.model.AuthUser;
import com.capvedu.model.Role;

public record UserProfileResponse(
        long id,
        String nombreCompleto,
        String correo,
        Role rol,
        String estado
) {
    public static UserProfileResponse from(AuthUser user) {
        return new UserProfileResponse(
                user.id(),
                user.nombreCompleto(),
                user.correo(),
                user.rol(),
                user.estado()
        );
    }
}
