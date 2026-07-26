package com.capvedu.util;

import com.capvedu.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileValidationTest {
    @Test
    void acceptsJpegUnderFiveMegabytes() {
        assertThatCode(() -> FileValidation.validateReceipt(
                "pago.jpeg", "image/jpeg", 1000, 5_242_880
        )).doesNotThrowAnyException();
    }

    @Test
    void rejectsPdf() {
        assertThatThrownBy(() -> FileValidation.validateReceipt(
                "pago.pdf", "application/pdf", 1000, 5_242_880
        )).isInstanceOf(ApiException.class)
          .hasMessageContaining("JPG");
    }

    @Test
    void rejectsOversizeFile() {
        assertThatThrownBy(() -> FileValidation.validateReceipt(
                "pago.png", "image/png", 5_242_881, 5_242_880
        )).isInstanceOf(ApiException.class)
          .hasMessageContaining("5 MB");
    }
}
