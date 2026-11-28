package com.trendmart.dao;

import com.trendmart.exception.ConflictException;
import com.trendmart.exception.DataAccessException;
import com.trendmart.exception.NotFoundException;
import com.trendmart.exception.ValidationException;
import com.trendmart.model.Product;
import com.trendmart.util.ConnectionProvider;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link ProductRepository} (full CRUD on the products table).
 *
 * <p>Every query uses a {@link PreparedStatement}, so user input can never change the shape
 * of the SQL (no SQL injection), and every resource is closed by try-with-resources.
 */
public class ProductDAO implements ProductRepository {

    /** Shared with {@link OrderDAO}: the column list that {@link #map(ResultSet)} expects. */
    static final String SELECT_PRODUCT =
        "SELECT p.product_id, p.product_name, c.category_name, p.description, p.price, "
        + "p.stock_quantity, p.image_url "
        + "FROM products p LEFT JOIN categories c ON p.category_id = c.category_id";

    private final ConnectionProvider connections;

    public ProductDAO(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public List<Product> findAll() {
        return query(SELECT_PRODUCT + " ORDER BY p.product_id", null);
    }

    @Override
    public Optional<Product> findById(Integer id) {
        List<Product> rows = query(SELECT_PRODUCT + " WHERE p.product_id = ?", id);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public List<Product> findByCategory(String category) {
        return query(SELECT_PRODUCT + " WHERE c.category_name = ? ORDER BY p.product_id", category);
    }

    @Override
    public List<Product> findLowStock(int threshold) {
        return query(SELECT_PRODUCT
            + " WHERE p.stock_quantity <= ? ORDER BY p.stock_quantity, p.product_id", threshold);
    }

    @Override
    public Product save(Product product) {
        try (Connection con = connections.getConnection()) {
            Integer categoryId = resolveCategoryId(con, product.getCategory());
            return product.getId() == 0 ? insert(con, product, categoryId) : update(con, product, categoryId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the product", e);
        }
    }

    @Override
    public boolean deleteById(int id) {
        String sql = "DELETE FROM products WHERE product_id = ?";
        try (Connection con = connections.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            // order_items still points at this product; keeping the history is more important.
            throw new ConflictException("This product appears in existing orders and cannot be deleted");
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete the product", e);
        }
    }

    // ---------------------------------------------------------------- helpers

    private Product insert(Connection con, Product p, Integer categoryId) throws SQLException {
        String sql = "INSERT INTO products(category_id, product_name, description, price, stock_quantity, image_url) "
            + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindColumns(ps, p, categoryId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No generated key returned for new product");
                }
                return p.withId(keys.getInt(1));
            }
        }
    }

    private Product update(Connection con, Product p, Integer categoryId) throws SQLException {
        String sql = "UPDATE products SET category_id = ?, product_name = ?, description = ?, "
            + "price = ?, stock_quantity = ?, image_url = ? WHERE product_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bindColumns(ps, p, categoryId);
            ps.setInt(7, p.getId());
            if (ps.executeUpdate() == 0) {
                throw new NotFoundException("Product " + p.getId() + " does not exist");
            }
            return p;
        }
    }

    private static void bindColumns(PreparedStatement ps, Product p, Integer categoryId) throws SQLException {
        if (categoryId == null) {
            ps.setNull(1, Types.INTEGER);
        } else {
            ps.setInt(1, categoryId);
        }
        ps.setString(2, p.getName());
        ps.setString(3, p.getDescription());
        ps.setBigDecimal(4, p.getPrice());
        ps.setInt(5, p.getStock());
        ps.setString(6, p.getImageUrl());
    }

    /** Turns a category name into its id. A blank name means "no category". */
    private static Integer resolveCategoryId(Connection con, String name) throws SQLException {
        if (name == null || name.isBlank()) {
            return null;
        }
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT category_id FROM categories WHERE category_name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new ValidationException("Unknown category: " + name);
    }

    /** Runs a SELECT with at most one bind value (a String or an Integer). */
    private List<Product> query(String sql, Object parameter) {
        List<Product> result = new ArrayList<>();
        try (Connection con = connections.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (parameter instanceof Integer number) {
                ps.setInt(1, number);
            } else if (parameter != null) {
                ps.setString(1, parameter.toString());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read products", e);
        }
        return result;
    }

    /** Converts the current row of a {@link #SELECT_PRODUCT} result into a {@link Product}. */
    static Product map(ResultSet rs) throws SQLException {
        return new Product(
            rs.getInt("product_id"),
            rs.getString("product_name"),
            rs.getString("category_name"),
            rs.getString("description"),
            rs.getBigDecimal("price"),
            rs.getInt("stock_quantity"),
            rs.getString("image_url"));
    }
}
