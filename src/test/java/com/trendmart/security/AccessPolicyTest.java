package com.trendmart.security;

import static com.trendmart.security.AccessPolicy.Decision.ALLOW;
import static com.trendmart.security.AccessPolicy.Decision.CSRF_REJECTED;
import static com.trendmart.security.AccessPolicy.Decision.FORBIDDEN;
import static com.trendmart.security.AccessPolicy.Decision.UNAUTHENTICATED;
import static com.trendmart.security.AccessPolicy.evaluate;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.trendmart.model.Role;
import org.junit.jupiter.api.Test;

/** Role-based authorization rules, tested without any servlet container. */
class AccessPolicyTest {

    @Test
    void anyoneMayBrowseProducts() {
        assertEquals(ALLOW, evaluate("GET", "/api/products", null, false));
        assertEquals(ALLOW, evaluate("GET", "/api/products/3", null, false));
    }

    @Test
    void loginAndRegistrationArePublic() {
        assertEquals(ALLOW, evaluate("POST", "/api/auth/login", null, true));
        assertEquals(ALLOW, evaluate("POST", "/api/auth/register", null, true));
        assertEquals(ALLOW, evaluate("GET", "/api/auth/me", null, false));
    }

    @Test
    void ordersNeedASignedInUser() {
        assertEquals(UNAUTHENTICATED, evaluate("POST", "/api/orders", null, true));
        assertEquals(UNAUTHENTICATED, evaluate("GET", "/api/orders/7", null, false));
        assertEquals(ALLOW, evaluate("POST", "/api/orders", Role.CUSTOMER, true));
        assertEquals(ALLOW, evaluate("GET", "/api/orders", Role.CUSTOMER, false));
    }

    @Test
    void changingProductsIsAdminOnly() {
        for (String method : new String[] {"POST", "PUT", "DELETE"}) {
            assertEquals(UNAUTHENTICATED, evaluate(method, "/api/products/3", null, true));
            assertEquals(FORBIDDEN, evaluate(method, "/api/products/3", Role.CUSTOMER, true));
            assertEquals(ALLOW, evaluate(method, "/api/products/3", Role.ADMIN, true));
        }
    }

    @Test
    void inventoryReportIsAdminOnlyEvenThoughItIsAGet() {
        assertEquals(UNAUTHENTICATED, evaluate("GET", "/api/products/low-stock", null, false));
        assertEquals(FORBIDDEN, evaluate("GET", "/api/products/low-stock", Role.CUSTOMER, false));
        assertEquals(ALLOW, evaluate("GET", "/api/products/low-stock", Role.ADMIN, false));
    }

    @Test
    void writesWithoutTheAjaxHeaderAreRejectedAsPossibleCsrf() {
        assertEquals(CSRF_REJECTED, evaluate("POST", "/api/orders", Role.CUSTOMER, false));
        assertEquals(CSRF_REJECTED, evaluate("DELETE", "/api/products/3", Role.ADMIN, false));
        assertEquals(CSRF_REJECTED, evaluate("POST", "/api/auth/login", null, false));
    }

    @Test
    void similarLookingPathsAreNotTreatedAsProtectedAreas() {
        // "/api/ordersX" is not "/api/orders" - the match is on whole path segments.
        assertEquals(ALLOW, evaluate("GET", "/api/ordersX", null, false));
    }
}
