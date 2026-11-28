package com.trendmart.dao;

import com.trendmart.exception.DataAccessException;
import com.trendmart.exception.NotFoundException;
import com.trendmart.exception.TrendMartException;
import com.trendmart.model.CartLine;
import com.trendmart.model.Order;
import com.trendmart.model.OrderItem;
import com.trendmart.model.OrderStatus;
import com.trendmart.model.Product;
import com.trendmart.util.ConnectionProvider;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link OrderRepository}.
 *
 * <p>The interesting method is {@link #placeOrder}: it runs as one database
 * <strong>transaction</strong> so that an order can never be half-saved.
 */
public class OrderDAO implements OrderRepository {

    private static final String SELECT_ORDER =
        "SELECT order_id, customer_id, order_date, status FROM orders";

    private final ConnectionProvider connections;

    public OrderDAO(ConnectionProvider connections) {
        this.connections = connections;
    }

    /**
     * Transaction steps:
     * <ol>
     *   <li>insert the order row;</li>
     *   <li>for each product (in id order, to avoid deadlocks): lock its row with
     *       {@code SELECT ... FOR UPDATE}, check the stock, reduce it, insert the order item;</li>
     *   <li>write the final total and {@code COMMIT}.</li>
     * </ol>
     * Any failure (unknown product, not enough stock, SQL error) triggers {@code ROLLBACK},
     * so stock is never reduced for an order that was not saved. The row lock stops two
     * customers from buying the last unit at the same time.
     */
    @Override
    public Order placeOrder(int customerId, List<CartLine> lines) {
        List<CartLine> ordered = new ArrayList<>(lines);
        ordered.sort(Comparator.comparingInt(CartLine::productId));

        try (Connection con = connections.getConnection()) {
            boolean previousAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                Order order = insertOrderRow(con, customerId);
                for (CartLine line : ordered) {
                    Product product = lockProduct(con, line.productId());
                    product.ensureAvailable(line.quantity());          // business rule lives in the model
                    reduceStock(con, product.getId(), line.quantity());
                    insertItem(con, order.getId(), product, line.quantity());
                    order.addItem(new OrderItem(product.getId(), product.getName(),
                        line.quantity(), product.getPrice()));
                }
                writeTotal(con, order);
                con.commit();
                return order;
            } catch (SQLException | TrendMartException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(previousAutoCommit);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not place the order", e);
        }
    }

    @Override
    public Optional<Order> findById(Integer id) {
        List<Order> rows = readOrders(SELECT_ORDER + " WHERE order_id = ?", id);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public List<Order> findAll() {
        return readOrders(SELECT_ORDER + " ORDER BY order_id DESC", null);
    }

    @Override
    public List<Order> findByCustomerId(int customerId) {
        return readOrders(SELECT_ORDER + " WHERE customer_id = ? ORDER BY order_id DESC", customerId);
    }

    // ---------------------------------------------------------------- transaction steps

    private static Order insertOrderRow(Connection con, int customerId) throws SQLException {
        String sql = "INSERT INTO orders(customer_id, status, total_amount) VALUES (?, ?, 0)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, customerId);
            ps.setString(2, OrderStatus.PENDING.name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No generated key returned for new order");
                }
                return new Order(keys.getInt(1), customerId, LocalDateTime.now(), OrderStatus.PENDING);
            }
        }
    }

    /** Reads a product and locks its row until the transaction ends. */
    private static Product lockProduct(Connection con, int productId) throws SQLException {
        // "FOR UPDATE OF p" locks only the products row, not the joined categories row (MySQL 8+).
        String sql = ProductDAO.SELECT_PRODUCT + " WHERE p.product_id = ? FOR UPDATE OF p";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException("Product " + productId + " does not exist");
                }
                return ProductDAO.map(rs);
            }
        }
    }

    private static void reduceStock(Connection con, int productId, int quantity) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE products SET stock_quantity = stock_quantity - ? WHERE product_id = ?")) {
            ps.setInt(1, quantity);
            ps.setInt(2, productId);
            ps.executeUpdate();
        }
    }

    private static void insertItem(Connection con, int orderId, Product product, int quantity) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO order_items(order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, orderId);
            ps.setInt(2, product.getId());
            ps.setInt(3, quantity);
            ps.setBigDecimal(4, product.getPrice());
            ps.executeUpdate();
        }
    }

    private static void writeTotal(Connection con, Order order) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE orders SET total_amount = ? WHERE order_id = ?")) {
            ps.setBigDecimal(1, order.getTotal());
            ps.setInt(2, order.getId());
            ps.executeUpdate();
        }
    }

    // ---------------------------------------------------------------- reading

    private List<Order> readOrders(String sql, Object parameter) {
        List<Order> orders = new ArrayList<>();
        try (Connection con = connections.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (parameter instanceof Integer number) {
                ps.setInt(1, number);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orders.add(new Order(
                        rs.getInt("order_id"),
                        rs.getInt("customer_id"),
                        rs.getTimestamp("order_date").toLocalDateTime(),
                        OrderStatus.valueOf(rs.getString("status"))));
                }
            }
            for (Order order : orders) {
                loadItems(con, order);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read orders", e);
        }
        return orders;
    }

    private static void loadItems(Connection con, Order order) throws SQLException {
        String sql = "SELECT oi.product_id, p.product_name, oi.quantity, oi.unit_price "
            + "FROM order_items oi JOIN products p ON p.product_id = oi.product_id "
            + "WHERE oi.order_id = ? ORDER BY oi.order_item_id";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, order.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    order.addItem(new OrderItem(rs.getInt("product_id"), rs.getString("product_name"),
                        rs.getInt("quantity"), rs.getBigDecimal("unit_price")));
                }
            }
        }
    }
}
