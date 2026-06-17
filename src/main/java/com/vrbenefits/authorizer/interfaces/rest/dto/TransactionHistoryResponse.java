package com.vrbenefits.authorizer.interfaces.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionHistoryResponse(
        @JsonProperty("id")             Long id,
        @JsonProperty("numeroCartao")   String numeroCartao,
        @JsonProperty("valor")          BigDecimal valor,
        @JsonProperty("status")         String status,
        @JsonProperty("motivoNegacao")  String motivoNegacao,
        @JsonProperty("saldoAntes")     BigDecimal saldoAntes,
        @JsonProperty("saldoDepois")    BigDecimal saldoDepois,
        @JsonProperty("clienteIp")      String clienteIp,
        @JsonProperty("userAgent")      String userAgent,
        @JsonProperty("chaveIdempotencia") String chaveIdempotencia,
        @JsonProperty("criadoEm")       Instant criadoEm
) {}
