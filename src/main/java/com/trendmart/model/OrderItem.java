package com.trendmart.model;

import java.math.BigDecimal;

/**
 * One purchased product inside an order. {@code unitPrice} is the price at the moment of
 * purchase, so later price changes do not rewrite history.
 */
public record OrderItem(int productId, String productName, int quantity, BigDecimal unitPrice) {

    /** Unit price multiplied by quantity. */
    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
