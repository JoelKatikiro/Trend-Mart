package com.trendmart.service;

import com.trendmart.dao.OrderRepository;
import com.trendmart.exception.NotFoundException;
import com.trendmart.exception.ValidationException;
import com.trendmart.model.CartLine;
import com.trendmart.model.Order;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Checkout rules. Validates the cart sent by the browser, then hands it to the repository,
 * which saves the order inside a single database transaction.
 *
 * <p>Prices are <strong>never</strong> taken from the browser: the repository reads the real
 * price from the database, so a tampered cart cannot buy anything cheaper.
 */
public class OrderService {

    static final int MAX_QUANTITY_PER_PRODUCT = 20;
    static final int MAX_DISTINCT_PRODUCTS = 50;

    private final OrderRepository orders;

    public OrderService(OrderRepository orders) {
        this.orders = orders;
    }

    /**
     * Turns a cart into an order.
     *
     * @param customerId the signed-in customer (taken from the session, never from the request body)
     * @param cart       lines from the browser; duplicate products are merged
     */
    public Order checkout(int customerId, List<CartLine> cart) {
        if (cart == null || cart.isEmpty()) {
            throw new ValidationException("Your bag is empty");
        }
        List<CartLine> merged = mergeDuplicates(cart);
        if (merged.size() > MAX_DISTINCT_PRODUCTS) {
            throw new ValidationException("An order can contain at most " + MAX_DISTINCT_PRODUCTS + " different products");
        }
        return orders.placeOrder(customerId, merged);
    }

    /** The customer's own orders, newest first. */
    public List<Order> historyFor(int customerId) {
        return orders.findByCustomerId(customerId);
    }

    /**
     * One order, visible only to its owner or to an administrator.
     * A foreign order is reported as "not found" so its existence is not revealed.
     */
    public Order getVisibleTo(int orderId, int requesterId, boolean requesterIsAdmin) {
        Order order = orders.findById(orderId)
            .orElseThrow(() -> new NotFoundException("Order " + orderId + " does not exist"));
        if (!requesterIsAdmin && order.getCustomerId() != requesterId) {
            throw new NotFoundException("Order " + orderId + " does not exist");
        }
        return order;
    }

    // ---------------------------------------------------------------- helpers

    /** Validates each line and adds up quantities of the same product, keeping first-seen order. */
    private static List<CartLine> mergeDuplicates(List<CartLine> cart) {
        Map<Integer, Integer> quantities = new LinkedHashMap<>();
        for (CartLine line : cart) {
            if (line == null || line.productId() <= 0) {
                throw new ValidationException("Each bag item needs a valid product id");
            }
            if (line.quantity() <= 0) {
                throw new ValidationException("Quantity must be at least 1");
            }
            quantities.merge(line.productId(), line.quantity(), Integer::sum);
        }
        List<CartLine> merged = new ArrayList<>();
        quantities.forEach((productId, quantity) -> {
            if (quantity > MAX_QUANTITY_PER_PRODUCT) {
                throw new ValidationException("You can buy at most " + MAX_QUANTITY_PER_PRODUCT + " of one product");
            }
            merged.add(new CartLine(productId, quantity));
        });
        return merged;
    }
}
