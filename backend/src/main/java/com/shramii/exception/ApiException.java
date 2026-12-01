package com.shramii.exception;

import org.springframework.http.HttpStatus;

/** Business error with the HTTP status that should be returned to the client. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
