package edu.academic.analysis.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import edu.academic.analysis.AcademicRecordCsvImporter;
import edu.academic.analysis.GpaSummary;
import edu.academic.analysis.ProgrammePdfImporter;
import edu.academic.analysis.ProgrammeXlsxImporter;
import edu.academic.analysis.dao.AcademicRecordDao;
import edu.academic.analysis.dao.DBManager;
import edu.academic.analysis.dao.PersistedRecord;
import edu.academic.analysis.dao.ProgrammeDao;
import edu.academic.analysis.dao.SettingsDao;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

public class RecordProgrammeServiceTest {
    private static final String TEST_DB_URL = "jdbc:derby:target/test-db-service;create=true";
    private static String previousDbUrl;

    private RecordProgrammeService service;
    private AcademicRecordDao recordDao;
    private ProgrammeDao programmeDao;

    @BeforeClass
    public static void initSchema() throws SQLException {
        previousDbUrl = System.getProperty("academic.db.url");
        System.setProperty("academic.db.url", TEST_DB_URL);
        DBManager.getInstance().initialize();
    }

    @AfterClass
    public static void restoreProperty() {
        if (previousDbUrl == null) {
            System.clearProperty("academic.db.url");
        } else {
            System.setProperty("academic.db.url", previousDbUrl);
        }
    }

    @Before
    public void setUp() throws SQLException {
        DBManager db = DBManager.getInstance();
        recordDao = new AcademicRecordDao(db);
        programmeDao = new ProgrammeDao(db);
        SettingsDao settingsDao = new SettingsDao(db);

        recordDao.deleteAll();
        programmeDao.deleteAll();
        try (Connection conn = db.getConnection();
                Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM SYSTEM_SETTINGS");
        }
        service = new RecordProgrammeService(recordDao, programmeDao, settingsDao);
    }

    @Test
    public void factoryReturnsExpectedImportersAndRejectsUnsupportedExtensions() {
        FileImporterFactory factory = new FileImporterFactory();

        assertTrue(factory.createRecordImporter(Path.of("records.csv"))
                instanceof AcademicRecordCsvImporter);
        assertTrue(factory.createProgrammeImporter(Path.of("programme.xlsx"))
                instanceof ProgrammeXlsxImporter);
        assertTrue(factory.createProgrammeImporter(Path.of("programme.pdf"))
                instanceof ProgrammePdfImporter);
        assertThrows(IllegalArgumentException.class,
                () -> factory.createRecordImporter(Path.of("records.txt")));
        assertThrows(IllegalArgumentException.class,
                () -> factory.createProgrammeImporter(Path.of("programme.csv")));
    }

    @Test
    public void addUpdateDeleteRecordPersistsAndNotifiesObserver() throws SQLException {
        AtomicInteger notifications = new AtomicInteger(0);
        service.addListener(notifications::incrementAndGet);

        int id = service.addRecord("CS101", "Programming", 3.0, 55.0);
        assertTrue(service.updateRecord(id, "CS101", "Programming", 3.0, 80.0));
        List<PersistedRecord> records = service.listRecords("", false);
        assertEquals(1, records.size());
        assertEquals(80.0, records.get(0).getRecord().getGrade(), 0.000_001);

        assertTrue(service.deleteRecord(id));
        assertTrue(service.listRecords("", false).isEmpty());
        assertEquals(3, notifications.get());
    }

    @Test
    public void firstRunSeedingPopulatesOnceAndRespectsSubsequentClear()
            throws SQLException, IOException {
        service.initializeSampleDataIfFirstRun();
        assertEquals(5, service.listRecords("", false).size());

        GpaSummary summary = service.calculateGpaSummary();
        assertEquals(2.900, summary.getOverallGpa().orElseThrow(), 0.001);
        assertEquals(2.660, summary.getMajorGpa().orElseThrow(), 0.001);

        service.clearRecords();
        service.initializeSampleDataIfFirstRun();
        assertTrue(service.listRecords("", false).isEmpty());
    }
}
