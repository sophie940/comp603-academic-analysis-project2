package edu.academic.analysis.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Opens caller-owned Derby connections and creates the Project 2 schema. */
public final class DBManager implements ConnectionProvider {
    private static final DBManager INSTANCE = new DBManager();

    private DBManager() {
    }

    public static DBManager getInstance() {
        return INSTANCE;
    }

    /** Call once at startup before opening the main window. */
    public synchronized void initialize() throws SQLException {
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                createIfMissing(connection, "ACADEMIC_RECORDS", """
                    record_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                    course_code VARCHAR(128) NOT NULL,
                    course_name VARCHAR(1024) NOT NULL,
                    credits DOUBLE NOT NULL CHECK (credits > 0),
                    grade DOUBLE NOT NULL CHECK (grade BETWEEN 0 AND 100)
                    """);
                createIfMissing(connection, "PROGRAMME_COURSES", """
                    course_code VARCHAR(128) PRIMARY KEY,
                    course_name VARCHAR(1024) NOT NULL,
                    credits DOUBLE NOT NULL CHECK (credits > 0),
                    category VARCHAR(256) NOT NULL,
                    is_relevant BOOLEAN NOT NULL
                    """);
                createIfMissing(connection, "SYSTEM_SETTINGS", """
                    setting_key VARCHAR(128) PRIMARY KEY,
                    setting_value VARCHAR(1024) NOT NULL
                    """);
                createIfMissing(connection, "SAVED_PLANS", """
                    plan_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
                    scope VARCHAR(32) NOT NULL,
                    baseline_gpa DOUBLE,
                    target_gpa DOUBLE NOT NULL,
                    projected_gpa DOUBLE,
                    status VARCHAR(64) NOT NULL,
                    selected_courses CLOB NOT NULL
                    """);
                connection.commit();
            } catch (SQLException failure) {
                connection.rollback();
                throw failure;
            }
        }
    }

    /** The optional academic.db.url property lets tests use an isolated database. */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(System.getProperty(
                "academic.db.url", "jdbc:derby:AcademicDB;create=true"));
    }

    private void createIfMissing(Connection connection, String table, String columns)
            throws SQLException {
        try (ResultSet matches = connection.getMetaData().getTables(
                null, connection.getSchema(), table, new String[]{"TABLE"})) {
            while (matches.next()) {
                if (table.equals(matches.getString("TABLE_NAME"))) {
                    return;
                }
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE " + table + " (" + columns + ")");
        }
    }
}
