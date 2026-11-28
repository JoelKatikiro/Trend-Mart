package com.trendmart.exception;

/**
 * Base class for every application-specific error.
 *
 * <p>Each subclass carries the HTTP status that the web layer should answer with, so the
 * servlets never need a long chain of {@code if/else} blocks: they simply catch
 * {@code TrendMartException} and write {@link #getStatus()} and {@link #getMessage()}.
 * The exception is unchecked so that business code stays free of boiler-plate
 * {@code throws} clauses.
 */
public class TrendMartException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final int status;

    public TrendMartException(int status, String message) {
        super(message);
        this.status = status;
    }

    public TrendMartException(int status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    /** HTTP status code that best describes this error (for example 400, 404 or 409). */
    public int getStatus() {
        return status;
    }
}
