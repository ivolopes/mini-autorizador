package com.vrbenefits.authorizer.interfaces.rest;

import com.vrbenefits.authorizer.application.exception.CardAlreadyExistsException;
import com.vrbenefits.authorizer.application.exception.CardNotFoundException;
import com.vrbenefits.authorizer.application.exception.TransactionDeniedException;
import com.vrbenefits.authorizer.application.exception.TransactionProcessingException;
import com.vrbenefits.authorizer.interfaces.rest.dto.CreateCardResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(CardAlreadyExistsException.class)
    public ResponseEntity<CreateCardResponse> handleCardAlreadyExists(CardAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(new CreateCardResponse(ex.getCardNumber(), ex.getPassword()));
    }

    @ExceptionHandler(CardNotFoundException.class)
    public ResponseEntity<Void> handleCardNotFound(CardNotFoundException ex) {
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(TransactionDeniedException.class)
    public ResponseEntity<String> handleTransactionDenied(TransactionDeniedException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ex.getReason().name());
    }

    @ExceptionHandler(TransactionProcessingException.class)
    public ResponseEntity<Map<String, String>> handleTransactionProcessing(TransactionProcessingException ex) {
        log.warn("Transaction could not be processed due to concurrency: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        var errors = new java.util.LinkedHashMap<String, String>();
        ex.getBindingResult().getFieldErrors().forEach(err ->
                errors.put(err.getField(), err.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errors);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "An unexpected error occurred"));
    }
}
