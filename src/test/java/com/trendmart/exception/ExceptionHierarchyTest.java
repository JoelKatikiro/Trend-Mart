package com.trendmart.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;

/** Each custom exception maps to the right HTTP status, and all share one parent. */
class ExceptionHierarchyTest {

    @Test
    void everyExceptionCarriesItsHttpStatus() {
        assertEquals(400, new ValidationException("x").getStatus());
        assertEquals(401, new AuthenticationException("x").getStatus());
        assertEquals(403, new AuthorizationException("x").getStatus());
        assertEquals(404, new NotFoundException("x").getStatus());
        assertEquals(409, new ConflictException("x").getStatus());
        assertEquals(409, new OutOfStockException("Shoes", 3, 1).getStatus());
        assertEquals(500, new DataAccessException("x", new SQLException("boom")).getStatus());
    }

    @Test
    void childExceptionsCanBeCaughtThroughTheirParents() {
        // OutOfStockException -> ConflictException -> TrendMartException
        assertThrows(ConflictException.class, () -> { throw new OutOfStockException("Shoes", 3, 1); });
        assertThrows(TrendMartException.class, () -> { throw new NotFoundException("gone"); });
    }

    @Test
    void dataAccessExceptionKeepsTheOriginalSqlErrorAsCause() {
        SQLException sql = new SQLException("connection refused");
        DataAccessException e = new DataAccessException("Could not read products", sql);
        assertSame(sql, e.getCause());
        assertNotNull(e.getMessage());
        assertEquals("Could not read products", e.getMessage()); // SQL text is not exposed in the message
    }
}
