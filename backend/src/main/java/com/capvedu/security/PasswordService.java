package com.capvedu.security;

import at.favre.lib.crypto.bcrypt.BCrypt;

public final class PasswordService {
    private final int cost;

    public PasswordService(int cost) {
        if (cost < 10 || cost > 14) {
            throw new IllegalArgumentException("BCRYPT_COST debe estar entre 10 y 14");
        }
        this.cost = cost;
    }

    public String hash(String plainPassword) {
        return BCrypt.withDefaults().hashToString(cost, plainPassword.toCharArray());
    }

    public boolean matches(String plainPassword, String passwordHash) {
        if (plainPassword == null || passwordHash == null) {
            return false;
        }
        return BCrypt.verifyer().verify(plainPassword.toCharArray(), passwordHash).verified;
    }
}
