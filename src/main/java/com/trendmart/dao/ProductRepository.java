package com.trendmart.dao;

import com.trendmart.model.Product;
import java.util.List;

/** Everything the application needs to do with the products table. */
public interface ProductRepository extends Repository<Product, Integer> {

    /** Products in the named category, in id order. */
    List<Product> findByCategory(String category);

    /** Products whose stock is {@code threshold} or lower, lowest stock first. */
    List<Product> findLowStock(int threshold);

    /**
     * Inserts the product when its id is 0, otherwise updates the row with that id.
     *
     * @return the stored product, including the generated id for an insert
     */
    Product save(Product product);

    /** Deletes a product. Returns {@code false} when it did not exist. */
    boolean deleteById(int id);
}
