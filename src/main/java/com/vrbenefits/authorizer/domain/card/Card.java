package com.vrbenefits.authorizer.domain.card;

import java.util.Objects;

public class Card {

    private final CardNumber cardNumber;
    private final String passwordHash;
    private Money balance;

    public Card(CardNumber cardNumber, String passwordHash) {
        this.cardNumber = Objects.requireNonNull(cardNumber);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.balance = Money.INITIAL_BALANCE;
    }

    public Card(CardNumber cardNumber, String passwordHash, Money balance) {
        this.cardNumber = Objects.requireNonNull(cardNumber);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.balance = Objects.requireNonNull(balance);
    }

    public AuthorizationResult authorize(String rawPassword, Money transactionAmount, PasswordVerifier verifier) {
        if (!verifier.matches(rawPassword, this.passwordHash)) {
            return AuthorizationResult.failure(AuthorizationFailureReason.SENHA_INVALIDA);
        }
        if (!this.balance.isGreaterThanOrEqualTo(transactionAmount)) {
            return AuthorizationResult.failure(AuthorizationFailureReason.SALDO_INSUFICIENTE);
        }
        this.balance = this.balance.subtract(transactionAmount);
        return AuthorizationResult.success();
    }

    public CardNumber getCardNumber() {
        return cardNumber;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Money getBalance() {
        return balance;
    }
}
