package com.capvedu.repository;

public final class DuplicateNameException extends RuntimeException {
    public DuplicateNameException(String name) {
        super("Nombre duplicado: " + name);
    }
}
