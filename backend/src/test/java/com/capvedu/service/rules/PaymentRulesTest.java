package com.capvedu.service.rules;

import com.capvedu.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentRulesTest {
    @Test
    void reviewsOnlyPendingReceipt() {
        assertThatCode(() -> PaymentRules.validateReviewStatus("en_revision", "aprobado"))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> PaymentRules.validateReviewStatus("aprobado", "rechazado"))
                .isInstanceOf(ApiException.class);
    }
}
