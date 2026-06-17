package com.vrbenefits.authorizer.interfaces.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateCardResponse(
        @JsonProperty("numeroCartao") String numeroCartao,
        @JsonProperty("senha") String senha
) {}
