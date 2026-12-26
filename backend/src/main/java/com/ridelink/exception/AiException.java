package com.ridelink.exception;

import org.springframework.http.HttpStatus;

// An AI problem with a message that is safe to show to the user.
public class AiException extends RuntimeException {

    private final HttpStatus status;

    public AiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
