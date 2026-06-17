package com.vrbenefits.authorizer.domain.card;

public record AuthorizationResult(boolean approved, AuthorizationFailureReason failureReason) {

    public static AuthorizationResult success() {
        return new AuthorizationResult(true, null);
    }

    public static AuthorizationResult failure(AuthorizationFailureReason reason) {
        return new AuthorizationResult(false, reason);
    }

    public boolean isApproved() {
        return approved;
    }
}
