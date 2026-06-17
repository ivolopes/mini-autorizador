package com.vrbenefits.authorizer.interfaces.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCardRequest(
        @JsonProperty("numeroCartao")
        @NotBlank(message = "Card number is required")
        @Pattern(regexp = "\\d{16}", message = "Card number must be exactly 16 digits")
        String numeroCartao,

        @JsonProperty("senha")
        @NotBlank(message = "Password is required")
        @Size(min = 4, max = 8, message = "Password must be between 4 and 8 characters")
        String senha
) {}
