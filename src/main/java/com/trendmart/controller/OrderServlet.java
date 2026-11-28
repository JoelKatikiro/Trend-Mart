package com.trendmart.controller;

import com.trendmart.listener.AppContextListener;
import com.trendmart.model.CartLine;
import com.trendmart.model.Order;
import com.trendmart.model.Role;
import com.trendmart.security.AuthContext;
import com.trendmart.service.OrderService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * Checkout and order history. Every route requires a signed-in user.
 *
 * <pre>
 *   POST /api/orders         {items:[{productId, quantity}, ...]}   place an order (201)
 *   GET  /api/orders                                                 my orders, newest first
 *   GET  /api/orders/{id}                                            one order (mine, or any if admin)
 * </pre>
 * The customer id always comes from the session, never from the request body.
 */
@WebServlet("/api/orders/*")
public class OrderServlet extends JsonServlet {
    private static final long serialVersionUID = 1L;

    /** JSON body of a checkout request. */
    public record CheckoutRequest(List<CartLine> items) {
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int customerId = AuthContext.requireUserId(req);
        CheckoutRequest in = readBody(req, CheckoutRequest.class);
        Order order = orders().checkout(customerId, in.items());
        resp.setHeader("Location", req.getContextPath() + "/api/orders/" + order.getId());
        send(resp, 201, order);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int customerId = AuthContext.requireUserId(req);
        String sub = subPath(req);
        if (sub.isEmpty()) {
            send(resp, 200, orders().historyFor(customerId));
        } else {
            boolean admin = AuthContext.role(req) == Role.ADMIN;
            send(resp, 200, orders().getVisibleTo(parseId(sub), customerId, admin));
        }
    }

    private OrderService orders() {
        return bean(AppContextListener.ORDER_SERVICE, OrderService.class);
    }
}
