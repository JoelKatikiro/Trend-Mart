package com.trendmart.exception;

/** The caller sent data that is missing, malformed or outside the allowed range (HTTP 400). */
public class ValidationException extends TrendMartException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(400, message);
    }
}
