package com.vrbenefits.authorizer.domain;

import com.vrbenefits.authorizer.domain.card.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

class CardTest {

    private static final CardNumber CARD_NUMBER = new CardNumber("6549873025634501");
    private static final String PASSWORD_HASH = "$2a$12$hash";
    private PasswordVerifier verifier;

    @BeforeEach
    void setUp() {
        verifier = (raw, hash) -> raw.equals("1234") && hash.equals(PASSWORD_HASH);
    }

    @Test
    void shouldCreateCardWithInitialBalance() {
        var card = new Card(CARD_NUMBER, PASSWORD_HASH);
        assertThat(card.getBalance().value()).isEqualByComparingTo("500.00");
    }

    @Test
    void shouldAuthorizeTransactionWithSufficientBalance() {
        var card = new Card(CARD_NUMBER, PASSWORD_HASH);
        var result = card.authorize("1234", Money.of(new BigDecimal("100.00")), verifier);

        assertThat(result.isApproved()).isTrue();
        assertThat(card.getBalance().value()).isEqualByComparingTo("400.00");
    }

    @Test
    void shouldDenyTransactionWithWrongPassword() {
        var card = new Card(CARD_NUMBER, PASSWORD_HASH);
        var result = card.authorize("wrong", Money.of(new BigDecimal("10.00")), verifier);

        assertThat(result.isApproved()).isFalse();
        assertThat(result.failureReason()).isEqualTo(AuthorizationFailureReason.SENHA_INVALIDA);
        assertThat(card.getBalance().value()).isEqualByComparingTo("500.00");
    }

    @Test
    void shouldDenyTransactionWithInsufficientBalance() {
        var card = new Card(CARD_NUMBER, PASSWORD_HASH, Money.of(new BigDecimal("5.00")));
        var result = card.authorize("1234", Money.of(new BigDecimal("10.00")), verifier);

        assertThat(result.isApproved()).isFalse();
        assertThat(result.failureReason()).isEqualTo(AuthorizationFailureReason.SALDO_INSUFICIENTE);
        assertThat(card.getBalance().value()).isEqualByComparingTo("5.00");
    }

    @Test
    void shouldDenyTransactionWithExactBalance() {
        var card = new Card(CARD_NUMBER, PASSWORD_HASH, Money.of(new BigDecimal("10.00")));
        var result = card.authorize("1234", Money.of(new BigDecimal("10.00")), verifier);

        assertThat(result.isApproved()).isTrue();
        assertThat(card.getBalance().value()).isEqualByComparingTo("0.00");
    }
}
