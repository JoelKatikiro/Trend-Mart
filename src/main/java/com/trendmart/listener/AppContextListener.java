package com.trendmart.listener;

import com.trendmart.dao.CustomerDAO;
import com.trendmart.dao.OrderDAO;
import com.trendmart.dao.ProductDAO;
import com.trendmart.service.AuthService;
import com.trendmart.service.OrderService;
import com.trendmart.service.ProductService;
import com.trendmart.util.DBConnection;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Application start-up and shut-down.
 *
 * <p>This is the one place where objects are created and connected:
 * pool -> DAOs -> services. Servlets then look the services up from the
 * {@link ServletContext}, which keeps them free of {@code new} calls and easy to reason about.
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    public static final String PRODUCT_SERVICE = "trendmart.productService";
    public static final String AUTH_SERVICE = "trendmart.authService";
    public static final String ORDER_SERVICE = "trendmart.orderService";
    private static final String POOL = "trendmart.pool";

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        DBConnection pool = DBConnection.fromEnvironment();

        context.setAttribute(POOL, pool);
        context.setAttribute(PRODUCT_SERVICE, new ProductService(new ProductDAO(pool)));
        context.setAttribute(AUTH_SERVICE, new AuthService(new CustomerDAO(pool)));
        context.setAttribute(ORDER_SERVICE, new OrderService(new OrderDAO(pool)));
        context.log("Trend Mart started: connection pool and services are ready");
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Object pool = event.getServletContext().getAttribute(POOL);
        if (pool instanceof DBConnection connection) {
            connection.close();
        }
    }
}
