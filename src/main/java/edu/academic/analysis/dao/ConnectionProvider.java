package edu.academic.analysis.dao;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Supplies JDBC connections for DAO operations without coupling DAOs to a
 * specific connection manager implementation.
 *
 * <p>Contract: every call to {@link #getConnection()} returns a fresh,
 * caller-owned {@link Connection}. The caller MUST close the returned
 * connection (typically via {@code try-with-resources}) when its operation or
 * transaction completes.
 */
@FunctionalInterface
public interface ConnectionProvider {
    /**
     * Opens and returns a new caller-owned JDBC connection.
     *
     * @return a newly opened {@link Connection} that the caller must close
     * @throws SQLException if a database access error occurs
     */
    Connection getConnection() throws SQLException;
}
