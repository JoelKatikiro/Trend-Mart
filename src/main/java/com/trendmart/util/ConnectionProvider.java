package com.trendmart.util;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Anything that can hand out JDBC connections.
 *
 * <p>The DAO classes depend on this small interface instead of a concrete pool, so the pool
 * can be swapped (or replaced by a test double) without touching any SQL code.
 */
@FunctionalInterface
public interface ConnectionProvider {

    /** Returns a connection. The caller must close it (try-with-resources) to return it to the pool. */
    Connection getConnection() throws SQLException;
}
