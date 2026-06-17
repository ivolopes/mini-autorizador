package com.vrbenefits.authorizer.interfaces.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TransactionRequest(
        @JsonProperty("numeroCartao")
        @NotBlank(message = "Card number is required")
        @Pattern(regexp = "\\d{16}", message = "Card number must be exactly 16 digits")
        String numeroCartao,

        @JsonProperty("senhaCartao")
        @NotBlank(message = "Password is required")
        String senhaCartao,

        @JsonProperty("valor")
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(integer = 15, fraction = 2, message = "Invalid amount format")
        BigDecimal valor
) {}
