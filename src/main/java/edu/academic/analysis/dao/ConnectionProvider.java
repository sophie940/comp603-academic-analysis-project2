package edu.academic.analysis.dao;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Provides a JDBC connection for DAO operations without coupling DAOs to a
 * specific connection manager implementation.
 */
@FunctionalInterface
public interface ConnectionProvider {
    Connection getConnection() throws SQLException;
}
