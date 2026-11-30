package edu.academic.analysis.dao;

import java.sql.SQLException;
import java.util.Optional;

/** Stores the current value of each planning rule. */
public final class SettingsDao {
    private final ConnectionProvider database;

    public SettingsDao(ConnectionProvider database) {
        this.database = database;
    }

    public Optional<String> get(String key) throws SQLException {
        try (var connection = database.getConnection();
             var query = connection.prepareStatement(
                     "SELECT setting_value FROM system_settings WHERE setting_key = ?")) {
            query.setString(1, key);
            try (var rows = query.executeQuery()) {
                return rows.next() ? Optional.of(rows.getString(1)) : Optional.empty();
            }
        }
    }

    public void save(String key, String value) throws SQLException {
        try (var connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try (var lock = connection.createStatement();
                 var update = connection.prepareStatement(
                         "UPDATE system_settings SET setting_value = ? WHERE setting_key = ?")) {
                lock.executeUpdate("LOCK TABLE system_settings IN EXCLUSIVE MODE");
                update.setString(1, value);
                update.setString(2, key);
                if (update.executeUpdate() == 0) {
                    try (var insert = connection.prepareStatement(
                            "INSERT INTO system_settings (setting_key, setting_value) VALUES (?, ?)")) {
                        insert.setString(1, key);
                        insert.setString(2, value);
                        insert.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            }
        }
    }
}
