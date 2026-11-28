package com.trendmart.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProductTest {
    @Test
    void storesAndReturnsProductDetails() {
        Product product = new Product(
            7,
            "Classic T-Shirt",
            "Clothing",
            "Everyday cotton tee",
            new BigDecimal("499.00"),
            30,
            "https://example.com/tshirt.jpg"
        );

        assertEquals(7, product.getId());
        assertEquals("Classic T-Shirt", product.getName());
        assertEquals("Clothing", product.getCategory());
        assertEquals("Everyday cotton tee", product.getDescription());
        assertEquals(new BigDecimal("499.00"), product.getPrice());
        assertEquals(30, product.getStock());
        assertEquals("https://example.com/tshirt.jpg", product.getImageUrl());
    }
}
