package com.vrbenefits.authorizer.infrastructure.security;

import com.vrbenefits.authorizer.domain.card.PasswordVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BCryptPasswordHasher implements PasswordHasher, PasswordVerifier {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
    private final String pepper;

    public BCryptPasswordHasher(@Value("${app.security.password-pepper}") String pepper) {
        this.pepper = pepper;
    }

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword + pepper);
    }

    @Override
    public boolean matches(String rawPassword, String hashedPassword) {
        return encoder.matches(rawPassword + pepper, hashedPassword);
    }
}
