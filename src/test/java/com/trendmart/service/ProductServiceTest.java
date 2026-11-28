package com.trendmart.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trendmart.exception.NotFoundException;
import com.trendmart.exception.ValidationException;
import com.trendmart.fake.InMemoryProductRepository;
import com.trendmart.model.Product;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductServiceTest {

    private InMemoryProductRepository repo;
    private ProductService service;

    @BeforeEach
    void setUp() {
        repo = new InMemoryProductRepository();
        repo.seed("Classic T-Shirt", "Clothing", "499.00", 30);
        repo.seed("Urban Sneakers", "Shoes", "1499.00", 3);
        repo.seed("Everyday Backpack", "Accessories", "899.00", 20);
        repo.seed("Minimal Wristwatch", "Accessories", "1199.00", 12);
        service = new ProductService(repo);
    }

    private static ProductInput input(String name, String price, Integer stock) {
        return new ProductInput(name, "Home", "A mug", price == null ? null : new BigDecimal(price), stock, null);
    }

    // ---- searching

    @Test
    void listWithoutFiltersReturnsEverything() {
        assertEquals(4, service.list(null, null).size());
        assertEquals(4, service.list("All", "").size());
    }

    @Test
    void listFiltersByCategory() {
        List<Product> accessories = service.list("Accessories", null);
        assertEquals(2, accessories.size());
        assertTrue(accessories.stream().allMatch(p -> p.getCategory().equals("Accessories")));
    }

    @Test
    void listSearchIsCaseInsensitiveAndTrimmed() {
        List<Product> found = service.list(null, "  SNEAK ");
        assertEquals(1, found.size());
        assertEquals("Urban Sneakers", found.get(0).getName());
    }

    @Test
    void categoryAndSearchCombine() {
        assertEquals(1, service.list("Accessories", "watch").size());
        assertEquals(0, service.list("Shoes", "watch").size());
    }

    // ---- read one

    @Test
    void getReturnsTheProduct() {
        assertEquals("Classic T-Shirt", service.get(1).getName());
    }

    @Test
    void getUnknownIdIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.get(999));
    }

    // ---- create / update / delete

    @Test
    void createStoresATrimmedProductWithAnIdAndTwoDecimalPrice() {
        Product created = service.create(input("  Ceramic Mug ", "199.5", 12));

        assertTrue(created.getId() > 0);
        assertEquals("Ceramic Mug", created.getName());
        assertEquals(new BigDecimal("199.50"), created.getPrice());
        assertEquals(12, created.getStock());
        assertEquals(5, repo.findAll().size());
    }

    @Test
    void createRejectsMissingOrInvalidFields() {
        assertThrows(ValidationException.class, () -> service.create(input(" ", "10", 1)));
        assertThrows(ValidationException.class, () -> service.create(input("Mug", null, 1)));
        assertThrows(ValidationException.class, () -> service.create(input("Mug", "-1", 1)));
        assertThrows(ValidationException.class, () -> service.create(input("Mug", "99999999", 1)));
        assertThrows(ValidationException.class, () -> service.create(input("Mug", "10", null)));
        assertThrows(ValidationException.class, () -> service.create(input("Mug", "10", -4)));
        assertThrows(ValidationException.class, () -> service.create(input("x".repeat(151), "10", 1)));
        assertEquals(4, repo.findAll().size()); // nothing was stored by the failed attempts
    }

    @Test
    void blankOptionalFieldsAreStoredAsNull() {
        Product p = service.create(new ProductInput("Mug", " ", "", new BigDecimal("10"), 1, "  "));
        assertNull(p.getCategory());
        assertNull(p.getDescription());
        assertNull(p.getImageUrl());
    }

    @Test
    void updateChangesPriceAndStockOfAnExistingProduct() {
        Product updated = service.update(2, input("Urban Sneakers", "1299", 40));

        assertEquals(2, updated.getId());
        assertEquals(new BigDecimal("1299.00"), service.get(2).getPrice());
        assertEquals(40, service.get(2).getStock());
    }

    @Test
    void updateOfUnknownProductIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.update(999, input("Mug", "10", 1)));
    }

    @Test
    void deleteRemovesTheProductAndUnknownIdIsNotFound() {
        service.delete(1);
        assertThrows(NotFoundException.class, () -> service.get(1));
        assertThrows(NotFoundException.class, () -> service.delete(1));
    }

    // ---- inventory report

    @Test
    void lowStockListsProductsAtOrBelowTheThresholdLowestFirst() {
        List<Product> low = service.lowStock(12);
        assertEquals(List.of("Urban Sneakers", "Minimal Wristwatch"),
            low.stream().map(Product::getName).toList());
        assertFalse(low.stream().anyMatch(p -> p.getStock() > 12));
    }

    @Test
    void lowStockRejectsNegativeThreshold() {
        assertThrows(ValidationException.class, () -> service.lowStock(-1));
    }
}
