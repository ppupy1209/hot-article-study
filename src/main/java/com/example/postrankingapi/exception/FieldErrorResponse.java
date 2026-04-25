package com.example.postrankingapi.exception;

public record FieldErrorResponse(
        String field,
        String message
) {
}
