package com.trendmart.model;

/** One line of a shopping cart as sent by the browser: which product and how many. */
public record CartLine(int productId, int quantity) {
}
