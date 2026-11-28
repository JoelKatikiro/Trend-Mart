package com.trendmart.fake;

import com.trendmart.dao.ProductRepository;
import com.trendmart.model.Product;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Test double: a {@link ProductRepository} that keeps products in a map instead of MySQL.
 * It lets the service classes be tested quickly, without a database.
 */
public class InMemoryProductRepository implements ProductRepository {

    private final Map<Integer, Product> rows = new TreeMap<>();
    private int nextId = 1;

    /** Adds a product with the next free id and returns it. */
    public Product seed(String name, String category, String price, int stock) {
        return save(new Product(0, name, category, name + " description",
            new java.math.BigDecimal(price), stock, null));
    }

    @Override
    public synchronized Optional<Product> findById(Integer id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public synchronized List<Product> findAll() {
        return new ArrayList<>(rows.values());
    }

    @Override
    public synchronized List<Product> findByCategory(String category) {
        return rows.values().stream().filter(p -> category.equals(p.getCategory())).toList();
    }

    @Override
    public synchronized List<Product> findLowStock(int threshold) {
        return rows.values().stream()
            .filter(p -> p.isLowStock(threshold))
            .sorted(java.util.Comparator.comparingInt(Product::getStock))
            .toList();
    }

    @Override
    public synchronized Product save(Product product) {
        Product stored = product.getId() == 0 ? product.withId(nextId++) : product;
        rows.put(stored.getId(), stored);
        return stored;
    }

    @Override
    public synchronized boolean deleteById(int id) {
        return rows.remove(id) != null;
    }
}
