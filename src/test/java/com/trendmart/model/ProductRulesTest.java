package com.trendmart.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trendmart.exception.OutOfStockException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Business rules that live inside {@link Product}. */
class ProductRulesTest {

    private static Product sneakers(int stock) {
        return new Product(3, "Urban Sneakers", "Shoes", "Comfortable", new BigDecimal("1499.00"), stock, null);
    }

    @Test
    void ensureAvailableAcceptsQuantityUpToStock() {
        sneakers(5).ensureAvailable(5); // exactly the stock: allowed, no exception
    }

    @Test
    void ensureAvailableRejectsMoreThanStockAndReportsNumbers() {
        OutOfStockException e = assertThrows(OutOfStockException.class, () -> sneakers(2).ensureAvailable(3));
        assertEquals(3, e.getRequested());
        assertEquals(2, e.getAvailable());
        assertEquals(409, e.getStatus());
    }

    @Test
    void withStockReturnsACopyAndLeavesTheOriginalUntouched() {
        Product original = sneakers(10);
        Product reduced = original.withStock(4);
        assertEquals(10, original.getStock());
        assertEquals(4, reduced.getStock());
        assertEquals(original.getName(), reduced.getName());
    }

    @Test
    void withIdKeepsEverythingElse() {
        Product saved = sneakers(7).withId(42);
        assertEquals(42, saved.getId());
        assertEquals("Urban Sneakers", saved.getName());
        assertEquals(7, saved.getStock());
    }

    @Test
    void lowStockIsInclusiveOfTheThreshold() {
        assertTrue(sneakers(5).isLowStock(5));
        assertTrue(sneakers(0).isLowStock(5));
        assertFalse(sneakers(6).isLowStock(5));
    }
}
