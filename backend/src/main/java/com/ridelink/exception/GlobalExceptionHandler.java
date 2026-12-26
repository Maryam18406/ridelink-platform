package com.ridelink.exception;

import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Handle invalid request fields
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage()));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", 400);
        response.put("error", "Validation Failed");
        response.put("errors", errors);

        return ResponseEntity.badRequest().body(response);
    }

    // Handle database constraint violations
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDatabaseError(
            DataIntegrityViolationException ex) {

        Throwable cause = ex;

        while (cause != null) {

            if (cause instanceof SQLException sqlException) {

                // MySQL duplicate entry
                if (sqlException.getErrorCode() == 1062) {
                    return buildResponse(
                            HttpStatus.CONFLICT,
                            "A record with these unique details already exists"
                    );
                }

                // MySQL foreign key constraint. MySQL can send 1216 and 1217
                // instead when the account has limited rights.
                if (sqlException.getErrorCode() == 1451 ||
                        sqlException.getErrorCode() == 1452 ||
                        sqlException.getErrorCode() == 1216 ||
                        sqlException.getErrorCode() == 1217) {
                    return buildResponse(
                            HttpStatus.CONFLICT,
                            "Operation conflicts with related database records"
                    );
                }
            }

            cause = cause.getCause();
        }

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Data violates a database constraint"
        );
    }

    // Handle invalid service arguments
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(
            IllegalArgumentException ex) {

        String message = ex.getMessage();

        if (message != null &&
                message.toLowerCase().contains("not found")) {

            return buildResponse(HttpStatus.NOT_FOUND, message);
        }

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid request data"
        );
    }

    // Handle entity validation errors
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(
            ConstraintViolationException ex) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Data does not satisfy validation requirements"
        );
    }

    // Handle malformed JSON
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidJson(
            HttpMessageNotReadableException ex) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid JSON format or field value"
        );
    }

    // Create a consistent error response
    private ResponseEntity<Map<String, Object>> buildResponse(
            HttpStatus status, String message) {

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("timestamp", LocalDateTime.now());
        response.put("status", status.value());
        response.put("error", status.getReasonPhrase());
        response.put("message", message);

        return ResponseEntity.status(status).body(response);
    }
}
