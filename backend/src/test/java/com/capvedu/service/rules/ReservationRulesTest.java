package com.capvedu.service.rules;

import com.capvedu.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservationRulesTest {
    @Test
    void detectsOverlap() {
        Instant aStart = Instant.parse("2026-08-01T10:00:00Z");
        Instant aEnd = Instant.parse("2026-08-01T11:00:00Z");
        Instant bStart = Instant.parse("2026-08-01T10:30:00Z");
        Instant bEnd = Instant.parse("2026-08-01T11:30:00Z");

        assertThat(ReservationRules.overlaps(aStart, aEnd, bStart, bEnd)).isTrue();
    }

    @Test
    void rejectsReservationWithoutActivePackage() {
        assertThatThrownBy(() -> ReservationRules.validateCanReserve(
                false, 4, true, Instant.now().plusSeconds(3600)
        )).isInstanceOf(ApiException.class)
          .hasMessageContaining("paquete activo");
    }
}
