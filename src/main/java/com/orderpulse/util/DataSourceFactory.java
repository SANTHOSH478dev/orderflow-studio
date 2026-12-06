package com.orderpulse.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Creates and manages the HikariCP connection pool using environment variables.
 * Never hardcodes database credentials or connection strings in source code.
 */
public final class DataSourceFactory {

    private static final Logger log = LoggerFactory.getLogger(DataSourceFactory.class);

    private DataSourceFactory() {
    }

    /**
     * Builds a HikariDataSource from environment variables:
     * - DB_URL (optional full JDBC URL; if absent, built from DB_HOST, DB_PORT, DB_NAME)
     * - DB_USER
     * - DB_PASSWORD
     * - DB_POOL_MAX_SIZE (default 10)
     * - DB_POOL_MIN_IDLE (default 2)
     */
    public static HikariDataSource createFromEnvironment() {
        String dbUrl = getEnv("DB_URL", null);
        if (dbUrl == null || dbUrl.isBlank()) {
            String host = getEnv("DB_HOST", "localhost");
            String port = getEnv("DB_PORT", "3306");
            String dbName = getEnv("DB_NAME", "orderpulse_db");
            dbUrl = String.format(
                    "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                    host, port, dbName
            );
        }

        String user = getEnv("DB_USER", "");
        String password = getEnv("DB_PASSWORD", "");
        int maxPoolSize = parseIntEnv("DB_POOL_MAX_SIZE", 10);
        int minIdle = parseIntEnv("DB_POOL_MIN_IDLE", 2);

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(dbUrl);
        config.setUsername(user);
        config.setPassword(password);
        config.setDriverClassName(resolveDriverClass(dbUrl));
        config.setPoolName("OrderPulse-HikariPool");
        config.setMaximumPoolSize(maxPoolSize);
        config.setMinimumIdle(minIdle);
        config.setConnectionTimeout(5000);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(1200000);
        config.setValidationTimeout(3000);

        // MySQL prepared statement cache optimizations
        if (dbUrl.startsWith("jdbc:mysql:")) {
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        }

        log.info("Initializing HikariCP pool '{}' for JDBC URL {}", config.getPoolName(), sanitizeJdbcUrl(dbUrl));
        return new HikariDataSource(config);
    }

    /**
     * Checks whether the DataSource can open a valid connection within 2 seconds.
     */
    public static boolean isHealthy(DataSource dataSource) {
        if (dataSource == null) {
            return false;
        }
        try (Connection conn = dataSource.getConnection()) {
            return conn.isValid(2);
        } catch (SQLException e) {
            log.warn("Database health check failed: {}", e.getMessage());
            return false;
        }
    }

    private static String resolveDriverClass(String jdbcUrl) {
        if (jdbcUrl.startsWith("jdbc:h2:")) {
            return "org.h2.Driver";
        }
        return "com.mysql.cj.jdbc.Driver";
    }

    private static String getEnv(String key, String defaultValue) {
        String val = System.getenv(key);
        if (val == null || val.isBlank()) {
            val = System.getProperty(key);
        }
        return (val == null || val.isBlank()) ? defaultValue : val.trim();
    }

    private static int parseIntEnv(String key, int defaultValue) {
        String val = getEnv(key, null);
        if (val == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static String sanitizeJdbcUrl(String url) {
        int queryIdx = url.indexOf('?');
        return queryIdx >= 0 ? url.substring(0, queryIdx) : url;
    }
}
