package com.vrbenefits.authorizer.application.exception;

import com.vrbenefits.authorizer.domain.card.AuthorizationFailureReason;

public class TransactionDeniedException extends RuntimeException {

    private final AuthorizationFailureReason reason;

    public TransactionDeniedException(AuthorizationFailureReason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public AuthorizationFailureReason getReason() {
        return reason;
    }
}
