package com.trendmart.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trendmart.exception.ValidationException;
import com.trendmart.model.CartLine;
import com.trendmart.model.Order;
import com.trendmart.model.OrderItem;
import com.trendmart.model.OrderStatus;
import com.trendmart.model.Product;
import com.trendmart.service.ProductInput;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonUtilTest {

    @Test
    void productUsesTheFieldNamesTheStorefrontExpects() {
        Product p = new Product(7, "Classic T-Shirt", "Clothing", "Soft tee", new BigDecimal("499.00"), 30, "http://x/y.jpg");
        String json = JsonUtil.toJson(p);

        assertTrue(json.contains("\"id\":7"));
        assertTrue(json.contains("\"name\":\"Classic T-Shirt\""));
        assertTrue(json.contains("\"price\":499.00"));
        assertTrue(json.contains("\"stock\":30"));
        assertTrue(json.contains("\"image\":\"http://x/y.jpg\""));   // imageUrl is renamed to "image"
        assertFalse(json.contains("imageUrl"));
    }

    @Test
    void specialCharactersAreEscapedSoTheJsonStaysValid() {
        // This is the scenario the old hand-written serializer was tested for.
        String json = JsonUtil.toJson(Map.of("text", "line\n\"quoted\" \\path\ttab"));
        assertEquals("{\"text\":\"line\\n\\\"quoted\\\" \\\\path\\ttab\"}", json);
    }

    @Test
    void nullFieldsAreWrittenAsJsonNull() {
        Product p = new Product(1, "Gift card", null, null, BigDecimal.TEN, 1, null);
        String json = JsonUtil.toJson(p);
        assertTrue(json.contains("\"category\":null"));
        assertTrue(json.contains("\"image\":null"));
    }

    @Test
    void ordersSerialiseDatesAsIsoTextAndStatusAsName() {
        Order order = new Order(5, 2, LocalDateTime.of(2026, 11, 28, 10, 30), OrderStatus.PENDING);
        order.addItem(new OrderItem(1, "Classic T-Shirt", 2, new BigDecimal("499.00")));
        String json = JsonUtil.toJson(order);

        assertTrue(json.contains("\"orderDate\":\"2026-11-28T10:30\""));
        assertTrue(json.contains("\"status\":\"PENDING\""));
        assertTrue(json.contains("\"total\":998.00"));
        assertTrue(json.contains("\"productName\":\"Classic T-Shirt\""));
    }

    @Test
    void requestBodiesAreParsedIntoRecords() {
        ProductInput in = JsonUtil.fromJson(
            "{\"name\":\"Mug\",\"category\":\"Home\",\"price\":199.5,\"stock\":12}", ProductInput.class);
        assertEquals("Mug", in.name());
        assertEquals(new BigDecimal("199.5"), in.price());
        assertEquals(12, in.stock().intValue());

        CartLine line = JsonUtil.fromJson("{\"productId\":3,\"quantity\":2}", CartLine.class);
        assertEquals(new CartLine(3, 2), line);
    }

    @Test
    void invalidOrEmptyBodiesBecomeValidationErrors() {
        assertThrows(ValidationException.class, () -> JsonUtil.fromJson("{not json", ProductInput.class));
        assertThrows(ValidationException.class, () -> JsonUtil.fromJson("", ProductInput.class));
        assertThrows(ValidationException.class, () -> JsonUtil.fromJson((String) null, ProductInput.class));
    }

    @Test
    void listsSerialiseAsJsonArrays() {
        assertEquals("[1,2,3]", JsonUtil.toJson(List.of(1, 2, 3)));
    }
}
