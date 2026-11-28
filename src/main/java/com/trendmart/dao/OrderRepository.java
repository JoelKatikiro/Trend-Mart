package com.trendmart.dao;

import com.trendmart.model.CartLine;
import com.trendmart.model.Order;
import java.util.List;

/** Everything the application needs to do with orders and order items. */
public interface OrderRepository extends Repository<Order, Integer> {

    /**
     * Places an order <em>atomically</em>: either the order, all its items and the stock
     * reductions are saved, or nothing is.
     *
     * @param lines at least one line; product ids must be unique
     * @throws com.trendmart.exception.NotFoundException   if a product does not exist
     * @throws com.trendmart.exception.OutOfStockException if a product has too little stock
     */
    Order placeOrder(int customerId, List<CartLine> lines);

    /** A customer's orders, newest first. */
    List<Order> findByCustomerId(int customerId);
}
