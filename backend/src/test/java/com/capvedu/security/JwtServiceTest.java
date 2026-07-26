package com.capvedu.security;

import com.capvedu.model.Role;
import com.capvedu.model.UserPrincipal;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    @Test
    void issuesAndVerifiesAccessToken() {
        JwtService service = new JwtService(
                "secreto-de-prueba-con-mas-de-treinta-y-dos-caracteres",
                "capv-edu-test",
                Duration.ofMinutes(5),
                Duration.ofDays(1)
        );
        UserPrincipal principal = new UserPrincipal(
                3L, "estudiante@capvedu.local", "Elena Estudiante", Role.ESTUDIANTE
        );

        TokenPair pair = service.issue(principal);
        UserPrincipal verified = service.verifyAccess(pair.accessToken());

        assertThat(verified).isEqualTo(principal);
        assertThat(pair.accessExpiresInSeconds()).isEqualTo(300);
    }
}
