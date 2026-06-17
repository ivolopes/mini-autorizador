package com.vrbenefits.authorizer.domain.card;

public interface PasswordVerifier {
    boolean matches(String rawPassword, String hashedPassword);
}
