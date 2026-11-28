package com.trendmart.exception;

/**
 * Wraps a checked {@link java.sql.SQLException}.
 *
 * <p>The public message is deliberately generic: SQL details must never reach the browser.
 * The original exception stays available as the {@linkplain #getCause() cause} for logging.
 */
public class DataAccessException extends TrendMartException {
    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(500, message, cause);
    }
}
