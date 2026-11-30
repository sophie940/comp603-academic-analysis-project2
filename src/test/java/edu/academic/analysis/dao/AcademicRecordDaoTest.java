package edu.academic.analysis.dao;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import edu.academic.analysis.AcademicRecord;
import edu.academic.analysis.ProgrammeCourse;
import edu.academic.analysis.StudyProgramme;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

public class AcademicRecordDaoTest {
    private static final String TEST_DB_URL = "jdbc:derby:target/test-db-dao;create=true";
    private static Connection sharedConnection;

    private AcademicRecordDao recordDao;
    private ProgrammeDao programmeDao;

    @BeforeClass
    public static void initDatabase() throws SQLException {
        sharedConnection = DriverManager.getConnection(TEST_DB_URL);
        ensureTableExists(
                "ACADEMIC_RECORDS",
                "CREATE TABLE ACADEMIC_RECORDS ("
                        + "RECORD_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, "
                        + "COURSE_CODE VARCHAR(32) NOT NULL, "
                        + "COURSE_NAME VARCHAR(120) NOT NULL, "
                        + "CREDITS DOUBLE NOT NULL, "
                        + "GRADE DOUBLE NOT NULL)");
        ensureTableExists(
                "PROGRAMME_COURSES",
                "CREATE TABLE PROGRAMME_COURSES ("
                        + "COURSE_CODE VARCHAR(32) PRIMARY KEY, "
                        + "COURSE_NAME VARCHAR(120) NOT NULL, "
                        + "CREDITS DOUBLE NOT NULL, "
                        + "CATEGORY VARCHAR(80) NOT NULL, "
                        + "IS_RELEVANT BOOLEAN NOT NULL)");
    }

    @AfterClass
    public static void closeDatabase() throws SQLException {
        if (sharedConnection != null && !sharedConnection.isClosed()) {
            sharedConnection.close();
        }
    }

    @Before
    public void setUp() throws SQLException {
        ConnectionProvider provider = () -> sharedConnection;
        recordDao = new AcademicRecordDao(provider);
        programmeDao = new ProgrammeDao(provider);
        recordDao.deleteAll();
        programmeDao.deleteAll();
    }

    @Test
    public void insertAndFindAllPreservesDuplicateAttempts() throws SQLException {
        int firstId = recordDao.insert(new AcademicRecord("CS101", "Programming", 3.0, 55.0));
        int secondId = recordDao.insert(new AcademicRecord("CS101", "Programming", 3.0, 88.0));

        List<PersistedRecord> all = recordDao.findAll();

        assertTrue(firstId > 0);
        assertTrue(secondId > firstId);
        assertEquals(2, all.size());
        assertEquals(55.0, all.get(0).getRecord().getGrade(), 0.000_001);
        assertEquals(88.0, all.get(1).getRecord().getGrade(), 0.000_001);
    }

    @Test
    public void updateAndDeleteByIdModifyTargetedAttemptOnly() throws SQLException {
        int firstId = recordDao.insert(new AcademicRecord("CS101", "Programming", 3.0, 55.0));
        int secondId = recordDao.insert(new AcademicRecord("MA101", "Calculus", 4.0, 82.0));

        boolean updated = recordDao.update(
                firstId, new AcademicRecord("CS101", "Programming", 3.0, 79.0));
        boolean deleted = recordDao.deleteById(secondId);

        List<PersistedRecord> remaining = recordDao.findAll();
        assertTrue(updated);
        assertTrue(deleted);
        assertEquals(1, remaining.size());
        assertEquals(79.0, remaining.get(0).getRecord().getGrade(), 0.000_001);
    }

    @Test
    public void findByFilterSupportsKeywordAndFailedOnly() throws SQLException {
        recordDao.insert(new AcademicRecord("CS101", "Programming", 3.0, 58.0));
        recordDao.insert(new AcademicRecord("MA101", "Calculus", 4.0, 82.0));
        recordDao.insert(new AcademicRecord("GE101", "Academic Writing", 2.0, 59.5));

        List<PersistedRecord> failedOnly = recordDao.findByFilter("", true, 60.0);
        List<PersistedRecord> keywordMatch = recordDao.findByFilter("calc", false, 60.0);

        assertEquals(2, failedOnly.size());
        assertEquals(1, keywordMatch.size());
        assertEquals("MA101", keywordMatch.get(0).getRecord().getCourseCode());
    }

    @Test
    public void programmeDaoSavesLoadsAndTogglesRelevance() throws SQLException {
        StudyProgramme programme = new StudyProgramme(List.of(
                new ProgrammeCourse("CS101", "Programming", 3.0, "学科必修", true),
                new ProgrammeCourse("GE101", "Writing", 2.0, "通识任选", false)));

        programmeDao.replaceAll(programme);
        boolean toggled = programmeDao.updateRelevance("GE101", true);
        StudyProgramme loaded = programmeDao.loadStudyProgramme();

        assertTrue(toggled);
        assertNotNull(loaded);
        assertEquals(2, loaded.getCourses().size());
        assertTrue(loaded.isRelevant(new AcademicRecord("GE101", "Writing", 2.0, 75.0)));
        assertFalse(programmeDao.updateRelevance("MISSING999", true));
    }

    private static void ensureTableExists(String tableName, String createSql) throws SQLException {
        DatabaseMetaData meta = sharedConnection.getMetaData();
        try (ResultSet tables = meta.getTables(null, null, tableName, null)) {
            if (!tables.next()) {
                try (Statement stmt = sharedConnection.createStatement()) {
                    stmt.executeUpdate(createSql);
                }
            }
        }
    }
}
