package edu.academic.analysis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertThrows;

import java.util.List;
import org.junit.Test;

public class WhatIfAnalyzerTest {
    private final WhatIfAnalyzer analyzer = new WhatIfAnalyzer();

    @Test
    public void simulationUsesMaximumOfOriginalAndExpectedGrade() {
        AcademicRecord original = new AcademicRecord("CS101", "Programming", 3.0, 90.0);

        double projected = analyzer.simulateOverall(
                List.of(original), List.of(original), 80.0).orElseThrow();

        assertEquals(4.0, projected, 0.000_001);
    }

    @Test
    public void simulationDoesNotMutateOriginalRecords() {
        AcademicRecord failed = new AcademicRecord("CS101", "Programming", 3.0, 50.0);
        List<AcademicRecord> records = List.of(failed);

        analyzer.simulateOverall(records, List.of(failed), 85.0);

        assertEquals(50.0, failed.getGrade(), 0.000_001);
        AcademicRecord changedCopy = failed.withGrade(85.0);
        assertNotSame(failed, changedCopy);
        assertEquals(50.0, failed.getGrade(), 0.000_001);
        assertEquals(85.0, changedCopy.getGrade(), 0.000_001);
    }

    @Test
    public void majorAnalysisRequiresStudyProgramme() {
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 70.0));

        assertThrows(IllegalArgumentException.class,
                () -> analyzer.analyseEach(records, null, GpaScope.MAJOR, 85.0));
    }

    @Test
    public void overallAnalysisWorksWithoutStudyProgramme() {
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 70.0));

        List<RetakeScenario> scenarios = analyzer.analyseOverall(records, 85.0);

        assertEquals(1, scenarios.size());
        assertEquals(GpaScope.OVERALL, scenarios.get(0).getScope());
        assertEquals(3.5, scenarios.get(0).getProjectedGpa().orElseThrow(), 0.000_001);
    }

    @Test
    public void majorWhatIfUsesCourseLevelRelevance() {
        StudyProgramme programme = new StudyProgramme(List.of(
                new ProgrammeCourse("CS101", "Programming", 3, "Shared", true),
                new ProgrammeCourse("GE101", "Writing", 2, "Shared", false)));
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3, 70),
                new AcademicRecord("GE101", "Writing", 2, 70));

        List<RetakeScenario> scenarios = analyzer.analyseEach(
                records, programme, GpaScope.MAJOR, 85.0);

        assertEquals(1, scenarios.size());
        assertEquals("CS101", scenarios.get(0).getSelectedCourses().get(0).getCourseCode());
    }
}
