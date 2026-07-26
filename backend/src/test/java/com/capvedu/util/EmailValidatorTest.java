package com.capvedu.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailValidatorTest {
    @Test
    void acceptsValidEmail() {
        assertThat(EmailValidator.isValid("estudiante@capvedu.local")).isTrue();
    }

    @Test
    void rejectsInvalidEmail() {
        assertThat(EmailValidator.isValid("correo-sin-dominio")).isFalse();
    }
}
