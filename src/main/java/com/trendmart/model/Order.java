package com.trendmart.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A customer's purchase: who bought, when, what, and the running total. */
public class Order {
    private final int id;
    private final int customerId;
    private final LocalDateTime orderDate;
    private final OrderStatus status;
    private final List<OrderItem> items = new ArrayList<>();
    private BigDecimal total = BigDecimal.ZERO;

    public Order(int id, int customerId, LocalDateTime orderDate, OrderStatus status) {
        this.id = id;
        this.customerId = customerId;
        this.orderDate = orderDate;
        this.status = status;
    }

    /** Adds a line and keeps {@link #getTotal()} in step. */
    public void addItem(OrderItem item) {
        items.add(item);
        total = total.add(item.lineTotal());
    }

    public int getId() {
        return id;
    }

    public int getCustomerId() {
        return customerId;
    }

    public LocalDateTime getOrderDate() {
        return orderDate;
    }

    public OrderStatus getStatus() {
        return status;
    }

    /** Read-only view; callers must use {@link #addItem(OrderItem)} to change the order. */
    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public BigDecimal getTotal() {
        return total;
    }
}
