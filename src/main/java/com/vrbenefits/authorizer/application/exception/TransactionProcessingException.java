package com.vrbenefits.authorizer.application.exception;

public class TransactionProcessingException extends RuntimeException {
    public TransactionProcessingException() {
        super("Transaction could not be processed due to high concurrency. Please retry.");
    }
}
