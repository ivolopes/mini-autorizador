package com.vrbenefits.authorizer.infrastructure.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class BCryptPasswordHasherTest {

    private static final String TEST_PEPPER = "test-pepper";
    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher(TEST_PEPPER);

    @Test
    void shouldHashPassword() {
        var hash = hasher.hash("1234");
        assertThat(hash).isNotEqualTo("1234");
        assertThat(hash).startsWith("$2a$");
    }

    @Test
    void shouldMatchCorrectPassword() {
        var hash = hasher.hash("1234");
        assertThat(hasher.matches("1234", hash)).isTrue();
    }

    @Test
    void shouldNotMatchWrongPassword() {
        var hash = hasher.hash("1234");
        assertThat(hasher.matches("wrong", hash)).isFalse();
    }

    @Test
    void shouldProduceDifferentHashesForSameInput() {
        var hash1 = hasher.hash("1234");
        var hash2 = hasher.hash("1234");
        assertThat(hash1).isNotEqualTo(hash2);
    }
}
