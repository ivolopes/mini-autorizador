package com.vrbenefits.authorizer.application.commands;

import java.math.BigDecimal;

public record AuthorizeTransactionCommand(
        String cardNumber,
        String password,
        BigDecimal amount,
        String clientIp,
        String userAgent,
        String idempotencyKey
) {}
