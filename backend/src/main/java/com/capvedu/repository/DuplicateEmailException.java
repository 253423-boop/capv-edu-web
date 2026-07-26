package com.capvedu.repository;

public final class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException(String email) {
        super("Correo ya registrado: " + email);
    }
}
