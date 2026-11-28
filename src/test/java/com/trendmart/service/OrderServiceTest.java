package com.trendmart.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.trendmart.exception.NotFoundException;
import com.trendmart.exception.OutOfStockException;
import com.trendmart.exception.ValidationException;
import com.trendmart.fake.InMemoryOrderRepository;
import com.trendmart.fake.InMemoryProductRepository;
import com.trendmart.model.CartLine;
import com.trendmart.model.Order;
import com.trendmart.model.OrderStatus;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrderServiceTest {

    private static final int CUSTOMER = 7;

    private InMemoryProductRepository products;
    private OrderService service;
    private int tshirtId;
    private int sneakersId;

    @BeforeEach
    void setUp() {
        products = new InMemoryProductRepository();
        tshirtId = products.seed("Classic T-Shirt", "Clothing", "499.00", 30).getId();
        sneakersId = products.seed("Urban Sneakers", "Shoes", "1499.00", 3).getId();
        service = new OrderService(new InMemoryOrderRepository(products));
    }

    private int stockOf(int productId) {
        return products.findById(productId).orElseThrow().getStock();
    }

    @Test
    void checkoutCreatesAPendingOrderWithTheDatabasePriceAndTotal() {
        Order order = service.checkout(CUSTOMER,
            List.of(new CartLine(tshirtId, 2), new CartLine(sneakersId, 1)));

        assertEquals(CUSTOMER, order.getCustomerId());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(2, order.getItems().size());
        assertEquals(new BigDecimal("2497.00"), order.getTotal()); // 2 x 499 + 1 x 1499
    }

    @Test
    void checkoutReducesStock() {
        service.checkout(CUSTOMER, List.of(new CartLine(tshirtId, 4), new CartLine(sneakersId, 3)));

        assertEquals(26, stockOf(tshirtId));
        assertEquals(0, stockOf(sneakersId));
    }

    @Test
    void duplicateLinesForTheSameProductAreMerged() {
        Order order = service.checkout(CUSTOMER,
            List.of(new CartLine(tshirtId, 1), new CartLine(tshirtId, 2)));

        assertEquals(1, order.getItems().size());
        assertEquals(3, order.getItems().get(0).quantity());
        assertEquals(27, stockOf(tshirtId));
    }

    @Test
    void buyingMoreThanTheStockFailsAndLeavesAllStockUntouched() {
        // The T-shirt line is fine, the sneakers line is not: the whole order must fail.
        OutOfStockException e = assertThrows(OutOfStockException.class, () ->
            service.checkout(CUSTOMER, List.of(new CartLine(tshirtId, 2), new CartLine(sneakersId, 4))));

        assertEquals(3, e.getAvailable());
        assertEquals(30, stockOf(tshirtId));
        assertEquals(3, stockOf(sneakersId));
        assertEquals(0, service.historyFor(CUSTOMER).size());
    }

    @Test
    void unknownProductIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.checkout(CUSTOMER, List.of(new CartLine(999, 1))));
    }

    @Test
    void emptyOrNullCartIsRejected() {
        assertThrows(ValidationException.class, () -> service.checkout(CUSTOMER, List.of()));
        assertThrows(ValidationException.class, () -> service.checkout(CUSTOMER, null));
    }

    @Test
    void invalidLinesAreRejectedBeforeTouchingStock() {
        assertThrows(ValidationException.class, () -> service.checkout(CUSTOMER, List.of(new CartLine(tshirtId, 0))));
        assertThrows(ValidationException.class, () -> service.checkout(CUSTOMER, List.of(new CartLine(tshirtId, -2))));
        assertThrows(ValidationException.class, () -> service.checkout(CUSTOMER, List.of(new CartLine(0, 1))));
        assertThrows(ValidationException.class, () -> service.checkout(CUSTOMER, List.of(new CartLine(tshirtId, 21))));
        assertEquals(30, stockOf(tshirtId));
    }

    @Test
    void tooManyDifferentProductsIsRejected() {
        List<CartLine> cart = new ArrayList<>();
        for (int i = 1; i <= 51; i++) {
            cart.add(new CartLine(i, 1));
        }
        assertThrows(ValidationException.class, () -> service.checkout(CUSTOMER, cart));
    }

    @Test
    void historyShowsOnlyTheCustomersOwnOrdersNewestFirst() {
        Order first = service.checkout(CUSTOMER, List.of(new CartLine(tshirtId, 1)));
        Order second = service.checkout(CUSTOMER, List.of(new CartLine(tshirtId, 1)));
        service.checkout(99, List.of(new CartLine(tshirtId, 1))); // someone else's order

        List<Order> history = service.historyFor(CUSTOMER);
        assertEquals(List.of(second.getId(), first.getId()), history.stream().map(Order::getId).toList());
    }

    @Test
    void anOrderIsVisibleToItsOwnerAndToAdminsButNotToOtherCustomers() {
        Order order = service.checkout(CUSTOMER, List.of(new CartLine(tshirtId, 1)));

        assertEquals(order.getId(), service.getVisibleTo(order.getId(), CUSTOMER, false).getId());
        assertEquals(order.getId(), service.getVisibleTo(order.getId(), 1, true).getId());
        // A stranger gets "not found", so the order's existence is not revealed.
        assertThrows(NotFoundException.class, () -> service.getVisibleTo(order.getId(), 99, false));
        assertThrows(NotFoundException.class, () -> service.getVisibleTo(12345, CUSTOMER, false));
    }
}
