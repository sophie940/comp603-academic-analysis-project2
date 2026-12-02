package edu.academic.analysis.dao;

import static org.junit.Assert.*;

import edu.academic.analysis.dao.PlanHistoryDao.SavedPlan;
import edu.academic.analysis.dao.PlanHistoryDao.Snapshot;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class PlanAndSettingsDaoTest {
    private static final String URL_PROPERTY = "academic.db.url";
    private static final String DATABASE = "jdbc:derby:target/test-db-plan-settings";
    private static final Snapshot PLAN =
            new Snapshot("programme", 2.5, 3.5, 3.25, "below target", "CS101, MA101");

    private final DBManager database = DBManager.getInstance();
    private final SettingsDao settings = new SettingsDao(database);
    private final PlanHistoryDao plans = new PlanHistoryDao(database);
    private String previousUrl;

    @Before
    public void setUp() throws SQLException {
        previousUrl = System.getProperty(URL_PROPERTY);
        System.setProperty(URL_PROPERTY, DATABASE + ";create=true");
        database.initialize();
        try (Connection connection = database.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM saved_plans");
            statement.executeUpdate("DELETE FROM system_settings");
        }
    }

    @After
    public void restoreDatabaseUrl() {
        if (previousUrl == null) {
            System.clearProperty(URL_PROPERTY);
        } else {
            System.setProperty(URL_PROPERTY, previousUrl);
        }
    }

    @Test
    public void dbManagerInitializeIsIdempotentAndCreatesAllFourTables() throws SQLException {
        database.initialize();
        database.initialize();

        Set<String> names = new HashSet<>();
        try (Connection connection = database.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            try (ResultSet tables = metadata.getTables(null, connection.getSchema(), "%",
                    new String[]{"TABLE"})) {
                while (tables.next()) {
                    names.add(tables.getString("TABLE_NAME"));
                }
            }
        }
        for (String table : List.of("ACADEMIC_RECORDS", "PROGRAMME_COURSES",
                "SYSTEM_SETTINGS", "SAVED_PLANS")) {
            assertTrue("Missing table " + table, names.contains(table));
        }
    }

    @Test
    public void settingsDaoInsertsUpdatesAndHandlesMissingKey() throws SQLException {
        assertEquals(Optional.empty(), settings.get("missing"));
        settings.save("scope", "all");
        assertEquals(Optional.of("all"), settings.get("scope"));
        settings.save("scope", "programme");
        assertEquals(Optional.of("programme"), settings.get("scope"));

        try (Connection connection = database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM system_settings")) {
            assertTrue(rows.next());
            assertEquals(1, rows.getInt(1));
        }
    }

    @Test
    public void planHistoryDaoSavesOrdersSupportsNullableGpasAndDeletes() throws SQLException {
        Snapshot boundary = new Snapshot("all", null, 3.0, null, "pending", "");
        int firstId = plans.save(PLAN);
        int secondId = plans.save(boundary);
        assertTrue(firstId > 0);
        assertTrue(secondId > firstId);

        List<SavedPlan> saved = plans.findAll();
        assertEquals(2, saved.size());
        SavedPlan newest = saved.get(0);
        SavedPlan oldest = saved.get(1);
        assertEquals(secondId, newest.id());
        assertEquals(boundary, newest.snapshot());
        assertNotNull(newest.createdAt());
        assertEquals(firstId, oldest.id());
        assertEquals(PLAN, oldest.snapshot());
        assertNotNull(oldest.createdAt());

        assertTrue(plans.delete(secondId));
        assertFalse(plans.delete(secondId));
        assertEquals(List.of(oldest), plans.findAll());
    }

    @Test
    public void settingsAndSavedPlansPersistAcrossDatabaseReconnect() throws SQLException {
        settings.save("scope", "programme");
        settings.save("target", "3.5");
        int id = plans.save(PLAN);
        List<SavedPlan> beforeShutdown = plans.findAll();
        assertEquals(1, beforeShutdown.size());
        assertEquals(id, beforeShutdown.get(0).id());
        assertEquals(PLAN, beforeShutdown.get(0).snapshot());
        assertNotNull(beforeShutdown.get(0).createdAt());

        SQLException shutdown = assertThrows(SQLException.class, () -> {
            try (Connection unexpected = DriverManager.getConnection(DATABASE + ";shutdown=true")) {
                fail("Derby returned a connection during shutdown");
            }
        });
        assertEquals("08006", shutdown.getSQLState());

        SettingsDao reconnectedSettings = new SettingsDao(database);
        assertEquals(Optional.of("programme"), reconnectedSettings.get("scope"));
        assertEquals(Optional.of("3.5"), reconnectedSettings.get("target"));
        assertEquals(beforeShutdown, new PlanHistoryDao(database).findAll());
    }

    @Test
    public void planAndSettingsDaosCloseEveryAcquiredConnection() throws SQLException {
        List<Connection> acquired = new ArrayList<>();
        ConnectionProvider trackingProvider = () -> {
            Connection connection = database.getConnection();
            acquired.add(connection);
            return connection;
        };

        SettingsDao trackedSettings = new SettingsDao(trackingProvider);
        PlanHistoryDao trackedPlans = new PlanHistoryDao(trackingProvider);
        trackedSettings.get("scope");
        trackedSettings.save("scope", "all");
        trackedSettings.save("scope", "programme");
        int id = trackedPlans.save(PLAN);
        trackedPlans.findAll();
        trackedPlans.delete(id);

        assertEquals(6, acquired.size());
        for (Connection connection : acquired) {
            assertTrue("Expected DAO connection to be closed", connection.isClosed());
        }
    }
}
