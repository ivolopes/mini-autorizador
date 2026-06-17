package com.vrbenefits.authorizer.domain;

import com.vrbenefits.authorizer.domain.card.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

class MoneyTest {

    @Test
    void shouldCreateMoney() {
        var money = Money.of(new BigDecimal("100.00"));
        assertThat(money.value()).isEqualByComparingTo("100.00");
    }

    @Test
    void shouldRejectNegativeAmount() {
        assertThatThrownBy(() -> Money.of(new BigDecimal("-1.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldSubtract() {
        var money = Money.of(new BigDecimal("100.00"));
        var result = money.subtract(Money.of(new BigDecimal("30.00")));
        assertThat(result.value()).isEqualByComparingTo("70.00");
    }

    @Test
    void shouldCompareCorrectly() {
        var hundred = Money.of(new BigDecimal("100.00"));
        var fifty = Money.of(new BigDecimal("50.00"));
        assertThat(hundred.isGreaterThanOrEqualTo(fifty)).isTrue();
        assertThat(fifty.isGreaterThanOrEqualTo(hundred)).isFalse();
        assertThat(hundred.isGreaterThanOrEqualTo(hundred)).isTrue();
    }

    @Test
    void shouldHaveCorrectInitialBalance() {
        assertThat(Money.INITIAL_BALANCE.value()).isEqualByComparingTo("500.00");
    }
}
