package com.trendmart.model;

/** Life-cycle of an order. Stored as text in {@code orders.status}. */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED
}
