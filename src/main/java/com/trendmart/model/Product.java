package com.trendmart.model;

import com.google.gson.annotations.SerializedName;
import com.trendmart.exception.OutOfStockException;
import java.math.BigDecimal;

/**
 * An item for sale. Instances are immutable: "changing" the stock or the id returns a new
 * object, which keeps the class safe to share between threads (servlets are multi-threaded).
 */
public class Product {
    private final int id;
    private final String name;
    private final String category;
    private final String description;
    private final BigDecimal price;
    private final int stock;

    /** The storefront JavaScript reads this field as {@code image}. */
    @SerializedName("image")
    private final String imageUrl;

    public Product(int id, String name, String category, String description,
                   BigDecimal price, int stock, String imageUrl) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.imageUrl = imageUrl;
    }

    /**
     * Business rule: a customer may not buy more units than are in stock.
     *
     * @throws OutOfStockException when {@code quantity} exceeds the available stock
     */
    public void ensureAvailable(int quantity) {
        if (quantity > stock) {
            throw new OutOfStockException(name, quantity, stock);
        }
    }

    /** True when the stock has dropped to {@code threshold} units or fewer. */
    public boolean isLowStock(int threshold) {
        return stock <= threshold;
    }

    /** Copy of this product with a different stock level. */
    public Product withStock(int newStock) {
        return new Product(id, name, category, description, price, newStock, imageUrl);
    }

    /** Copy of this product with the id assigned by the database. */
    public Product withId(int newId) {
        return new Product(newId, name, category, description, price, stock, imageUrl);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    public String getImageUrl() {
        return imageUrl;
    }
}
