package com.capvedu.service.rules;

import com.capvedu.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionRulesTest {
    @Test
    void startsOnlyAcceptedReservation() {
        assertThatCode(() -> SessionRules.validateStart("confirmada", false))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> SessionRules.validateStart("solicitada", false))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void finishesOnlyInProgressReservation() {
        assertThatCode(() -> SessionRules.validateFinish("en_curso"))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> SessionRules.validateFinish("confirmada"))
                .isInstanceOf(ApiException.class);
    }
}
