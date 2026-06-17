package com.vrbenefits.authorizer.application.exception;

public class CardAlreadyExistsException extends RuntimeException {

    private final String cardNumber;
    private final String password;

    public CardAlreadyExistsException(String cardNumber, String password) {
        super("Card already exists: " + cardNumber);
        this.cardNumber = cardNumber;
        this.password = password;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public String getPassword() {
        return password;
    }
}
