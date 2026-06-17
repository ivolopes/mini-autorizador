package com.vrbenefits.authorizer.domain;

import com.vrbenefits.authorizer.domain.card.CardNumber;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.*;

class CardNumberTest {

    @Test
    void shouldCreateValidCardNumber() {
        var cn = new CardNumber("6549873025634501");
        assertThat(cn.value()).isEqualTo("6549873025634501");
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "12345678901234567", "abcd1234567890ab", "", "654987302563450a"})
    void shouldRejectInvalidCardNumbers(String invalid) {
        assertThatThrownBy(() -> new CardNumber(invalid))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNull() {
        assertThatThrownBy(() -> new CardNumber(null))
                .isInstanceOf(NullPointerException.class);
    }
}
