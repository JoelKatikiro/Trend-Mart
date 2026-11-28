package com.trendmart.controller;

import com.trendmart.exception.ValidationException;
import com.trendmart.listener.AppContextListener;
import com.trendmart.model.Product;
import com.trendmart.security.AuthContext;
import com.trendmart.service.ProductInput;
import com.trendmart.service.ProductService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Product catalogue API.
 *
 * <pre>
 *   GET    /api/products[?category=Shoes&amp;q=sneaker]  public   list / search
 *   GET    /api/products/{id}                        public   one product
 *   GET    /api/products/low-stock[?threshold=5]     admin    inventory report
 *   POST   /api/products                             admin    create
 *   PUT    /api/products/{id}                        admin    update (price, stock ...)
 *   DELETE /api/products/{id}                        admin    delete
 * </pre>
 * {@code SecurityFilter} already blocks non-admins; the servlet checks again as a second layer.
 */
@WebServlet("/api/products/*")
public class ProductServlet extends JsonServlet {
    private static final long serialVersionUID = 1L;

    private static final int DEFAULT_LOW_STOCK_THRESHOLD = 5;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ProductService products = products();
        String sub = subPath(req);

        if (sub.isEmpty()) {
            send(resp, 200, products.list(req.getParameter("category"), req.getParameter("q")));
        } else if (sub.equals("/low-stock")) {
            AuthContext.requireAdmin(req);
            send(resp, 200, products.lowStock(intParameter(req, "threshold", DEFAULT_LOW_STOCK_THRESHOLD)));
        } else {
            send(resp, 200, products.get(parseId(sub)));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthContext.requireAdmin(req);
        if (!subPath(req).isEmpty()) {
            throw new ValidationException("POST goes to /api/products, not to a single product");
        }
        Product created = products().create(readBody(req, ProductInput.class));
        resp.setHeader("Location", req.getContextPath() + "/api/products/" + created.getId());
        send(resp, 201, created);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthContext.requireAdmin(req);
        int id = parseId(requireIdPath(req));
        send(resp, 200, products().update(id, readBody(req, ProductInput.class)));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthContext.requireAdmin(req);
        products().delete(parseId(requireIdPath(req)));
        resp.setStatus(204);
    }

    // ---------------------------------------------------------------- helpers

    private ProductService products() {
        return bean(AppContextListener.PRODUCT_SERVICE, ProductService.class);
    }

    private static String requireIdPath(HttpServletRequest req) {
        String sub = subPath(req);
        if (sub.isEmpty()) {
            throw new ValidationException("A product id is required, for example /api/products/3");
        }
        return sub;
    }

    private static int intParameter(HttpServletRequest req, String name, int fallback) {
        String raw = req.getParameter(name);
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Parameter \"" + name + "\" must be a whole number");
        }
    }
}
