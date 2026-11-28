package com.trendmart.service;

import java.math.BigDecimal;

/**
 * The JSON body an administrator sends to create or update a product.
 *
 * <p>Wrapper types ({@code Integer}, {@code BigDecimal}) are used on purpose: a missing field
 * arrives as {@code null}, which lets {@link ProductService} report "price is required"
 * instead of silently treating it as 0.
 */
public record ProductInput(String name, String category, String description,
                           BigDecimal price, Integer stock, String image) {
}
