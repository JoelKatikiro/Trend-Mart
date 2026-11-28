package com.trendmart.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * MySQL connection <em>pool</em> built on HikariCP.
 *
 * <p>Opening a fresh TCP connection for every request is slow. The pool keeps a few
 * connections open and lends them out, which is what a real web application needs.
 *
 * <p>Settings come from environment variables so that no password is ever committed:
 * <ul>
 *   <li>{@code TRENDMART_DB_URL} - JDBC URL (defaults to a local MySQL)</li>
 *   <li>{@code TRENDMART_DB_USER} / {@code TRENDMART_DB_PASSWORD} - credentials</li>
 *   <li>{@code TRENDMART_DB_POOL_SIZE} - maximum pooled connections (default 10)</li>
 * </ul>
 */
public final class DBConnection implements ConnectionProvider, AutoCloseable {

    private static final String DEFAULT_URL =
        "jdbc:mysql://localhost:3306/trend_mart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private final HikariDataSource dataSource;

    private DBConnection(HikariDataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Creates the pool from environment variables. Call {@link #close()} on shutdown. */
    public static DBConnection fromEnvironment() {
        HikariConfig config = new HikariConfig();
        config.setPoolName("trendmart-pool");
        // Naming the driver explicitly makes sure it is found inside a Tomcat web application.
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(env("TRENDMART_DB_URL", DEFAULT_URL));
        // Never silently fall back to MySQL's powerful root account or an empty password.
        // A dedicated application account must be configured explicitly before deployment.
        config.setUsername(requiredEnv("TRENDMART_DB_USER"));
        config.setPassword(requiredEnv("TRENDMART_DB_PASSWORD"));
        config.setMaximumPoolSize(Integer.parseInt(env("TRENDMART_DB_POOL_SIZE", "10")));
        config.setMinimumIdle(2);
        config.setConnectionTimeout(10_000);
        // The pool starts lazily so the web application can boot even if MySQL is still starting.
        config.setInitializationFailTimeout(-1);
        return new DBConnection(new HikariDataSource(config));
    }

    @Override
    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void close() {
        dataSource.close();
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String requiredEnv(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Required environment variable is not set: " + key);
        }
        return value;
    }
}
