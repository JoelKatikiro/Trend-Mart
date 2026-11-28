package com.trendmart.fake;

import com.trendmart.dao.OrderRepository;
import com.trendmart.dao.ProductRepository;
import com.trendmart.exception.NotFoundException;
import com.trendmart.model.CartLine;
import com.trendmart.model.Order;
import com.trendmart.model.OrderItem;
import com.trendmart.model.OrderStatus;
import com.trendmart.model.Product;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Test double for {@link OrderRepository}. It follows the same contract as the JDBC version:
 * the order is all-or-nothing, so if any line fails no stock is reduced.
 */
public class InMemoryOrderRepository implements OrderRepository {

    private final ProductRepository products;
    private final List<Order> orders = new ArrayList<>();
    private int nextId = 1;

    public InMemoryOrderRepository(ProductRepository products) {
        this.products = products;
    }

    @Override
    public synchronized Order placeOrder(int customerId, List<CartLine> lines) {
        // Phase 1: check everything first (nothing is changed yet).
        List<Product> found = new ArrayList<>();
        for (CartLine line : lines) {
            Product p = products.findById(line.productId())
                .orElseThrow(() -> new NotFoundException("Product " + line.productId() + " does not exist"));
            p.ensureAvailable(line.quantity());
            found.add(p);
        }
        // Phase 2: apply.
        Order order = new Order(nextId++, customerId, LocalDateTime.now(), OrderStatus.PENDING);
        for (int i = 0; i < lines.size(); i++) {
            Product p = found.get(i);
            int quantity = lines.get(i).quantity();
            products.save(p.withStock(p.getStock() - quantity));
            order.addItem(new OrderItem(p.getId(), p.getName(), quantity, p.getPrice()));
        }
        orders.add(order);
        return order;
    }

    @Override
    public synchronized List<Order> findByCustomerId(int customerId) {
        return orders.stream()
            .filter(o -> o.getCustomerId() == customerId)
            .sorted(Comparator.comparingInt(Order::getId).reversed())
            .toList();
    }

    @Override
    public synchronized Optional<Order> findById(Integer id) {
        return orders.stream().filter(o -> o.getId() == id).findFirst();
    }

    @Override
    public synchronized List<Order> findAll() {
        return new ArrayList<>(orders);
    }
}
