package edu.academic.analysis.service;

import edu.academic.analysis.*;
import edu.academic.analysis.dao.*;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static edu.academic.analysis.GpaScope.*;
import static org.junit.Assert.*;

public class DiagnosisPlanServiceTest {
    private static final double EPS = 1e-10;
    private final DBManager db = DBManager.getInstance();
    private final DiagnosisPlanService service = new DiagnosisPlanService(db);
    private final AcademicRecord cs = new AcademicRecord("CS101", "Computing", 1, 55);
    private final AcademicRecord math = new AcademicRecord("MA101", "Math", 1, 65);
    private final AcademicRecord sport = new AcademicRecord("PE101", "Sport", 1, 95);
    private String previousUrl;
    private final AcademicRecordDao records = new AcademicRecordDao(db);
    private final ProgrammeDao programmes = new ProgrammeDao(db);

    @Before public void setUp() throws Exception {
        previousUrl = System.setProperty("academic.db.url", "jdbc:derby:target/test-db-diagnosis-service;create=true");
        db.initialize();
        records.replaceAll(List.of(cs.withGrade(35), cs, math, sport));
        programmes.replaceAll(new StudyProgramme(List.of(
                new ProgrammeCourse("CS101", "Computing", 1, "core", true),
                new ProgrammeCourse("MA101", "Math", 1, "core", true),
                new ProgrammeCourse("PE101", "Sport", 1, "core", false))));
        try (var connection = db.getConnection();
             var statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM saved_plans");
            statement.executeUpdate("DELETE FROM system_settings");
        }
    }

    @After public void tearDown() {
        if (previousUrl == null) System.clearProperty("academic.db.url");
        else System.setProperty("academic.db.url", previousUrl);
    }

    @Test public void settingsUseContractKeysAndDefaults() throws Exception {
        assertEquals(new PlanningSettings(60, 85, 3, OVERALL), service.loadSettings());
        var dao = new SettingsDao(db);
        dao.save("max_retake_courses", "1");
        assertEquals(new PlanningSettings(60, 85, 1, OVERALL), service.loadSettings());
        var settings = new PlanningSettings(0, 100, 2, MAJOR);
        service.saveSettings(settings);
        assertEquals("0.0", dao.get("pass_grade").get());
        assertEquals("100.0", dao.get("expected_retake_grade").get());
        assertEquals("2", dao.get("max_retake_courses").get());
        assertEquals("MAJOR", dao.get("gpa_scope").get());
        assertEquals(settings, new DiagnosisPlanService().loadSettings());
    }

    @Test public void invalidRulesAreRejected() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> new PlanningSettings(-1, 85, 1, OVERALL));
        assertThrows(IllegalArgumentException.class, () -> new PlanningSettings(60, 101, 1, OVERALL));
        assertThrows(IllegalArgumentException.class, () -> new PlanningSettings(60, 85, 0, OVERALL));
        assertThrows(IllegalArgumentException.class, () -> new PlanningSettings(60, 85, 3, null));
        for (var entry : List.of(List.of("expected_retake_grade", "NaN"), List.of("pass_grade", "-1"),
                List.of("max_retake_courses", "0"), List.of("max_retake_courses", "three"),
                List.of("gpa_scope", "UNKNOWN"))) {
            service.saveSettings(PlanningSettings.DEFAULTS);
            new SettingsDao(db).save(entry.get(0), entry.get(1));
            assertThrows(IllegalArgumentException.class, service::loadSettings);
        }
    }

    @Test public void bothScopesUseHighestAttemptsAndScopedDenominators() throws Exception {
        for (var scope : GpaScope.values()) {
            boolean major = scope == MAJOR;
            double baseline = major ? 0.75 : 2;
            var courses = service.listEffectiveCourses(scope);
            assertEquals(major ? List.of("CS101", "MA101") : List.of("CS101", "MA101", "PE101"),
                    courses.stream().map(AcademicRecord::getCourseCode).toList());
            assertEquals(55, courses.get(0).getGrade(), EPS);
            assertEquals(baseline, service.currentGpa(scope).getAsDouble(), EPS);
            var singles = service.analyseEach(scope, 85);
            assertEquals(courses.size(), singles.size());
            var first = singles.get(0);
            assertEquals(scope, first.getScope());
            assertEquals(major ? 2.5 : 9.5 / 3, first.getProjectedGpa().getAsDouble(), EPS);
            var simulation = service.simulate(scope, List.of(cs.withGrade(35), math), 85);
            assertEquals(55, simulation.getSelectedCourses().get(0).getGrade(), EPS);
            double projected = major ? 3.5 : 11.5 / 3;
            assertEquals(baseline, simulation.getBaselineGpa().getAsDouble(), EPS);
            assertEquals(projected, simulation.getProjectedGpa().getAsDouble(), EPS);
            assertEquals(projected - baseline, simulation.getImprovement().getAsDouble(), EPS);

            var bundle = service.generatePlan(3.7, new PlanningSettings(70, 85, 2, scope));
            var result = bundle.recommendation();
            assertSame(result, bundle.report().getRecommendation().get());
            assertEquals(baseline, bundle.baselineGpa().getAsDouble(), EPS);
            assertEquals(singles.size(), bundle.report().getSingleCourseScenarios().size());
            assertEquals(scope, result.getScope());
            assertEquals(70, result.getPassGrade(), EPS);
            assertEquals(2, result.getMaxCourses());
            assertEquals(major ? RecommendationStatus.NOT_REACHED_WITHIN_LIMIT : RecommendationStatus.TARGET_REACHED,
                    result.getStatus());
            assertEquals(projected, result.getPlans().get(0).getProjectedGpa().getAsDouble(), EPS);
        }
        assertThrows(IllegalArgumentException.class, () -> service.simulate(MAJOR, List.of(sport), 85));
        assertThrows(IllegalArgumentException.class,
                () -> service.generatePlan(3, new PlanningSettings(70, 85, 1, OVERALL)));
    }

    @Test public void majorRequiresStoredProgramme() throws Exception {
        programmes.deleteAll();
        assertEquals(2, service.currentGpa(OVERALL).getAsDouble(), EPS);
        assertTrue(assertThrows(IllegalStateException.class, () -> service.currentGpa(MAJOR))
                .getMessage().contains("programme"));
        assertThrows(IllegalStateException.class, () -> service.listEffectiveCourses(MAJOR));
        assertThrows(IllegalStateException.class, () -> service.analyseEach(MAJOR, 85));
        assertThrows(IllegalStateException.class, () -> service.simulate(MAJOR, List.of(cs), 85));
        assertThrows(IllegalStateException.class, () -> service.generatePlan(3, new PlanningSettings(60, 85, 2, MAJOR)));
    }

    @Test public void snapshotAndExportKeepGeneratedInputsAcrossLaterChanges() throws Exception {
        var rules = new PlanningSettings(70, 90, 2, MAJOR);
        service.saveSettings(rules);
        var bundle = service.generatePlan(3.8, service.loadSettings());
        Path expected = Path.of("target", "diagnosis-expected.txt");
        new AnalysisReportExporter().export(expected, bundle.report());
        records.replaceAll(List.of(sport));
        programmes.deleteAll();
        service.saveSettings(PlanningSettings.DEFAULTS);
        var newer = service.generatePlan(3, service.loadSettings());
        int newerId = service.savePlanSnapshot(newer);
        int id = service.savePlanSnapshot(bundle);
        var saved = service.listSavedPlans();
        assertEquals(List.of(id, newerId), saved.stream().map(PlanHistoryDao.SavedPlan::id).toList());
        assertEquals("(none)", saved.get(1).snapshot().selectedCourses());
        assertEquals(new PlanHistoryDao.Snapshot("MAJOR", 0.75, 3.8, 4.0, "TARGET_REACHED",
                "CS101(55.00->90.00), MA101(65.00->90.00)"), saved.get(0).snapshot());
        Path actual = Path.of("target", "diagnosis-actual.txt");
        service.exportAnalysisReport(actual, bundle);
        assertArrayEquals(Files.readAllBytes(expected), Files.readAllBytes(actual));
        assertTrue(Files.readString(actual).contains("CS101 Computing | 55.00 | 90.00"));
        assertTrue(service.deleteSavedPlan(id));
        assertFalse(service.deleteSavedPlan(id));
        assertEquals(List.of(saved.get(1)), service.listSavedPlans());
    }
}
