package com.trendmart.service;

import com.trendmart.dao.ProductRepository;
import com.trendmart.exception.NotFoundException;
import com.trendmart.exception.ValidationException;
import com.trendmart.model.Product;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * Catalogue rules: searching, and validated create / update / delete.
 *
 * <p>The service talks to a {@link ProductRepository} <em>interface</em>, so it works with the
 * MySQL DAO in production and with an in-memory fake in unit tests.
 */
public class ProductService {

    static final int MAX_NAME_LENGTH = 150;
    static final BigDecimal MAX_PRICE = new BigDecimal("1000000");

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    /**
     * Lists products, optionally narrowed by category and/or a search word.
     *
     * @param category exact category name, or {@code null}/blank/"All" for every category
     * @param query    case-insensitive text matched against name, category and description
     */
    public List<Product> list(String category, String query) {
        boolean allCategories = category == null || category.isBlank() || "All".equalsIgnoreCase(category);
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);

        return products.findAll().stream()
            .filter(p -> allCategories || category.equals(p.getCategory()))
            .filter(p -> needle.isEmpty() || searchableText(p).contains(needle))
            .toList();
    }

    public Product get(int id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Product " + id + " does not exist"));
    }

    public Product create(ProductInput input) {
        return products.save(toProduct(0, input));
    }

    public Product update(int id, ProductInput input) {
        get(id); // 404 first if the product does not exist
        return products.save(toProduct(id, input));
    }

    public void delete(int id) {
        if (!products.deleteById(id)) {
            throw new NotFoundException("Product " + id + " does not exist");
        }
    }

    /** Inventory report: products at or below {@code threshold} units, lowest first. */
    public List<Product> lowStock(int threshold) {
        if (threshold < 0) {
            throw new ValidationException("Threshold must not be negative");
        }
        return products.findLowStock(threshold);
    }

    // ---------------------------------------------------------------- validation

    private static Product toProduct(int id, ProductInput in) {
        if (in.name() == null || in.name().isBlank()) {
            throw new ValidationException("Product name is required");
        }
        if (in.name().trim().length() > MAX_NAME_LENGTH) {
            throw new ValidationException("Product name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        if (in.price() == null) {
            throw new ValidationException("Price is required");
        }
        if (in.price().signum() < 0 || in.price().compareTo(MAX_PRICE) > 0) {
            throw new ValidationException("Price must be between 0 and " + MAX_PRICE.toPlainString());
        }
        if (in.stock() == null) {
            throw new ValidationException("Stock quantity is required");
        }
        if (in.stock() < 0) {
            throw new ValidationException("Stock quantity must not be negative");
        }
        return new Product(id, in.name().trim(), blankToNull(in.category()), blankToNull(in.description()),
            in.price().setScale(2, java.math.RoundingMode.HALF_UP), in.stock(), blankToNull(in.image()));
    }

    private static String searchableText(Product p) {
        return (p.getName() + " " + nullToEmpty(p.getCategory()) + " " + nullToEmpty(p.getDescription()))
            .toLowerCase(Locale.ROOT);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
