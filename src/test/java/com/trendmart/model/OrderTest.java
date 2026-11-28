package com.trendmart.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class OrderTest {

    @Test
    void totalIsTheSumOfAllLineTotals() {
        Order order = new Order(1, 9, LocalDateTime.now(), OrderStatus.PENDING);
        order.addItem(new OrderItem(1, "Classic T-Shirt", 2, new BigDecimal("499.00")));  // 998.00
        order.addItem(new OrderItem(2, "Urban Sneakers", 1, new BigDecimal("1499.00")));  // 1499.00

        assertEquals(new BigDecimal("2497.00"), order.getTotal());
        assertEquals(2, order.getItems().size());
    }

    @Test
    void newOrderStartsWithZeroTotal() {
        Order order = new Order(1, 9, LocalDateTime.now(), OrderStatus.PENDING);
        assertEquals(BigDecimal.ZERO, order.getTotal());
    }

    @Test
    void itemListCannotBeChangedFromOutside() {
        Order order = new Order(1, 9, LocalDateTime.now(), OrderStatus.PENDING);
        assertThrows(UnsupportedOperationException.class,
            () -> order.getItems().add(new OrderItem(1, "x", 1, BigDecimal.ONE)));
    }

    @Test
    void lineTotalMultipliesPriceByQuantity() {
        assertEquals(new BigDecimal("1797.00"),
            new OrderItem(3, "Everyday Backpack", 2, new BigDecimal("898.50")).lineTotal());
    }
}
