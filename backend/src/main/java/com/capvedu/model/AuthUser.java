package com.capvedu.model;

public record AuthUser(
        long id,
        String nombreCompleto,
        String correo,
        String contrasenaHash,
        String estado,
        Role rol
) {
    public boolean active() {
        return "activo".equalsIgnoreCase(estado);
    }

    public UserPrincipal principal() {
        return new UserPrincipal(id, correo, nombreCompleto, rol);
    }
}
