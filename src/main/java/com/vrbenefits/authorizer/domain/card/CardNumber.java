package com.vrbenefits.authorizer.domain.card;

import java.util.Objects;

public record CardNumber(String value) {

    public CardNumber {
        Objects.requireNonNull(value, "Card number must not be null");
        if (!value.matches("\\d{16}")) {
            throw new IllegalArgumentException("Card number must be exactly 16 digits");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
