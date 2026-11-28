package com.trendmart.exception;

/**
 * A customer asked for more units than the warehouse holds.
 *
 * <p>Extends {@link ConflictException}, so it is also an HTTP 409 and can be caught either
 * specifically or through its parents.
 */
public class OutOfStockException extends ConflictException {
    private static final long serialVersionUID = 1L;

    private final int requested;
    private final int available;

    public OutOfStockException(String productName, int requested, int available) {
        super("Only " + available + " of \"" + productName + "\" left in stock (requested " + requested + ")");
        this.requested = requested;
        this.available = available;
    }

    public int getRequested() {
        return requested;
    }

    public int getAvailable() {
        return available;
    }
}
