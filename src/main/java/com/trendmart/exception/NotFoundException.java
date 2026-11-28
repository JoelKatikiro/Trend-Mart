package com.trendmart.exception;

/** The requested product, order or customer does not exist (HTTP 404). */
public class NotFoundException extends TrendMartException {
    private static final long serialVersionUID = 1L;

    public NotFoundException(String message) {
        super(404, message);
    }
}
