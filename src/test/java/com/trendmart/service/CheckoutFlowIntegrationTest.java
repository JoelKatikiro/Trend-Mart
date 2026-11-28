package com.trendmart.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trendmart.exception.OutOfStockException;
import com.trendmart.fake.InMemoryCustomerRepository;
import com.trendmart.fake.InMemoryOrderRepository;
import com.trendmart.fake.InMemoryProductRepository;
import com.trendmart.model.CartLine;
import com.trendmart.model.Order;
import com.trendmart.model.Product;
import com.trendmart.model.Role;
import com.trendmart.model.User;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Integration test: wires the three real services together (only the repositories are
 * in-memory) and walks a complete shop story from registration to order history.
 */
class CheckoutFlowIntegrationTest {

    @Test
    void customerRegistersLogsInBuysAndSeesTheOrder_adminManagesInventory() {
        InMemoryProductRepository productRepo = new InMemoryProductRepository();
        InMemoryCustomerRepository customerRepo = new InMemoryCustomerRepository();
        ProductService catalogue = new ProductService(productRepo);
        AuthService auth = new AuthService(customerRepo);
        OrderService orders = new OrderService(new InMemoryOrderRepository(productRepo));

        // Admin sets up the catalogue.
        User adminAccount = auth.register("Ravi Shah", "ravi@example.com", "Admin-pass-1", null);
        customerRepo.changeRole(adminAccount.getId(), Role.ADMIN);
        User admin = auth.login("ravi@example.com", "Admin-pass-1");
        assertTrue(admin.canManageCatalog());

        Product sneakers = catalogue.create(new ProductInput(
            "Urban Sneakers", "Shoes", "Comfortable", new BigDecimal("1500"), 5, null));

        // Customer signs up, signs in and buys 2 pairs.
        auth.register("Asha Rao", "asha@example.com", "Sunny-day-42", "Greater Noida");
        User asha = auth.login("asha@example.com", "Sunny-day-42");
        assertFalse(asha.canManageCatalog());

        Order order = orders.checkout(asha.getId(), List.of(new CartLine(sneakers.getId(), 2)));
        assertEquals(new BigDecimal("3000.00"), order.getTotal());
        assertEquals(3, catalogue.get(sneakers.getId()).getStock());

        // The admin sees the product in the low-stock report and later raises the price.
        assertEquals(1, catalogue.lowStock(5).size());
        catalogue.update(sneakers.getId(), new ProductInput(
            "Urban Sneakers", "Shoes", "Comfortable", new BigDecimal("1800"), 3, null));

        // History keeps the price the customer actually paid.
        Order remembered = orders.getVisibleTo(order.getId(), asha.getId(), false);
        assertEquals(new BigDecimal("1500.00"), remembered.getItems().get(0).unitPrice());
        assertEquals(new BigDecimal("3000.00"), remembered.getTotal());

        // A second purchase of more than the remaining 3 pairs is refused.
        assertThrows(OutOfStockException.class,
            () -> orders.checkout(asha.getId(), List.of(new CartLine(sneakers.getId(), 4))));
        assertEquals(1, orders.historyFor(asha.getId()).size());
        assertEquals(3, catalogue.get(sneakers.getId()).getStock());
    }
}
