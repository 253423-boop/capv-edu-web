package com.capvedu.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordServiceTest {
    @Test
    void hashesAndVerifiesPassword() {
        PasswordService service = new PasswordService(10);
        String hash = service.hash("DemoEstudiante123!");

        assertThat(hash).doesNotContain("DemoEstudiante123!");
        assertThat(service.matches("DemoEstudiante123!", hash)).isTrue();
        assertThat(service.matches("incorrecta", hash)).isFalse();
    }
}
