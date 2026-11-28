package com.trendmart.exception;

/** The caller is signed in but their role does not allow the action (HTTP 403). */
public class AuthorizationException extends TrendMartException {
    private static final long serialVersionUID = 1L;

    public AuthorizationException(String message) {
        super(403, message);
    }
}
