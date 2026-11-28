package com.trendmart.exception;

/** The request is valid but clashes with the current state of the data (HTTP 409). */
public class ConflictException extends TrendMartException {
    private static final long serialVersionUID = 1L;

    public ConflictException(String message) {
        super(409, message);
    }
}
