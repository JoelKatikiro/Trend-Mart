package com.trendmart.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Inheritance and polymorphism: the same call on a {@link User} behaves per subclass. */
class UserPolymorphismTest {

    @Test
    void factoryPicksTheSubclassMatchingTheRole() {
        User customer = User.create(Role.CUSTOMER, 1, "Asha Rao", "asha@example.com", null);
        User admin = User.create(Role.ADMIN, 2, "Ravi Shah", "ravi@example.com", null);

        assertTrue(customer instanceof Customer);
        assertTrue(admin instanceof Admin);
        assertEquals(Role.CUSTOMER, customer.getRole());
        assertEquals(Role.ADMIN, admin.getRole());
    }

    @Test
    void sameMethodCallGivesDifferentAnswersPerSubclass() {
        List<User> users = List.of(
            User.create(Role.CUSTOMER, 1, "Asha Rao", "asha@example.com", null),
            User.create(Role.ADMIN, 2, "Ravi Shah", "ravi@example.com", null));

        // Only the declared type "User" is used here; the real class decides the result.
        assertFalse(users.get(0).canManageCatalog());
        assertTrue(users.get(1).canManageCatalog());
        assertEquals("Asha Rao (Customer)", users.get(0).displayLabel());
        assertEquals("Ravi Shah (Admin)", users.get(1).displayLabel());
    }
}
