package com.capvedu.service.rules;

import com.capvedu.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RatingRulesTest {
    @Test
    void acceptsOneToFiveStarsAfterCompletion() {
        assertThatCode(() -> RatingRules.validate(true, false, 5))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsDuplicateOrOutOfRangeRating() {
        assertThatThrownBy(() -> RatingRules.validate(true, true, 5))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> RatingRules.validate(true, false, 0))
                .isInstanceOf(ApiException.class);
    }
}
