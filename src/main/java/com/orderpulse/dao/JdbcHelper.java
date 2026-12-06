package com.orderpulse.dao;

import com.orderpulse.exception.AppException;
import com.orderpulse.exception.DatabaseUnavailableException;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLTransientConnectionException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Shared JDBC helper methods for safe exception mapping, rollback, and timestamp conversion.
 */
final class JdbcHelper {

    private JdbcHelper() {
    }

    static AppException translateSqlException(String contextMessage, SQLException e) {
        if (isConnectionFailure(e)) {
            return new DatabaseUnavailableException("Database service is temporarily unavailable. Please try again shortly.", e);
        }
        return new AppException(500, contextMessage, e);
    }

    static boolean isConnectionFailure(SQLException e) {
        if (e instanceof SQLTransientConnectionException || e instanceof SQLNonTransientConnectionException) {
            return true;
        }
        String sqlState = e.getSQLState();
        if (sqlState != null && sqlState.startsWith("08")) {
            return true;
        }
        // HikariCP throws SQLTransientConnectionException on pool timeout; also check causal chain
        Throwable cause = e.getCause();
        while (cause != null) {
            if (cause instanceof java.net.ConnectException || cause instanceof java.net.SocketTimeoutException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // Best effort rollback
            }
        }
    }

    static void restoreAutoCommitQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ignored) {
                // Connection will be closed/discarded by pool
            }
        }
    }

    static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime();
    }
}
