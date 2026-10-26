package edu.academic.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

class GpaCalculatorTest {
    private final GpaCalculator calculator = new GpaCalculator();

    @Test
    void calculatesWeightedOverallGpa() {
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 90.0),
                new AcademicRecord("MA101", "Calculus", 2.0, 80.0));

        OptionalDouble result = calculator.calculateOverall(records);

        assertTrue(result.isPresent());
        assertEquals(3.6, result.getAsDouble(), 0.000_001);
    }

    @Test
    void duplicateCourseCodeUsesHighestGrade() {
        List<AcademicRecord> records = List.of(
                new AcademicRecord("cs101", "Programming", 3.0, 55.0),
                new AcademicRecord("CS101", "Programming", 3.0, 90.0));

        OptionalDouble result = calculator.calculateOverall(records);

        assertEquals(4.0, result.orElseThrow(), 0.000_001);
    }

    @Test
    void duplicateCourseCodeRejectsInconsistentIdentity() {
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 55.0),
                new AcademicRecord("CS101", "Different name", 3.0, 90.0));

        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateOverall(records));
    }

    @Test
    void gradePointTableUsesRequiredBoundaries() {
        assertEquals(0.0, calculator.toGradePoint(59.0));
        assertEquals(1.0, calculator.toGradePoint(60.0));
        assertEquals(2.0, calculator.toGradePoint(70.0));
        assertEquals(3.0, calculator.toGradePoint(80.0));
        assertEquals(4.0, calculator.toGradePoint(90.0));
        assertEquals(5.0, calculator.toGradePoint(100.0));
    }

    @Test
    void duplicateCourseCodeRejectsInconsistentCredits() {
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 55.0),
                new AcademicRecord("CS101", "Programming", 4.0, 90.0));

        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateOverall(records));
    }

    @Test
    void relevanceIsDecidedPerCourseEvenWithinSameCategory() {
        ProgrammeCourse relevant = new ProgrammeCourse(
                "CS101", "Programming", 3.0, "Shared", true);
        ProgrammeCourse notRelevant = new ProgrammeCourse(
                "GE101", "Writing", 3.0, "Shared", false);
        StudyProgramme programme = new StudyProgramme(List.of(relevant, notRelevant));
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 100.0),
                new AcademicRecord("GE101", "Writing", 3.0, 60.0));

        GpaSummary summary = calculator.calculate(records, programme);

        assertEquals(5.0, summary.getMajorGpa().orElseThrow(), 0.000_001);
    }

    @Test
    void defaultChineseCategoriesProduceExpectedMajorGpa() {
        ProgrammeCourse required = new ProgrammeCourse("A", "A", 1, "学科必修");
        ProgrammeCourse limitedMajor = new ProgrammeCourse("B", "B", 1, "学科限选");
        ProgrammeCourse optionalGeneral = new ProgrammeCourse("C", "C", 1, "通识任选");
        ProgrammeCourse limitedGeneral = new ProgrammeCourse("D", "D", 1, "通识限选");
        StudyProgramme programme = new StudyProgramme(List.of(
                required, limitedMajor, optionalGeneral, limitedGeneral));
        List<AcademicRecord> records = List.of(
                new AcademicRecord("A", "A", 1, 100),
                new AcademicRecord("B", "B", 1, 80),
                new AcademicRecord("C", "C", 1, 60),
                new AcademicRecord("D", "D", 1, 60));

        assertTrue(required.isRelevant());
        assertTrue(limitedMajor.isRelevant());
        assertTrue(!optionalGeneral.isRelevant());
        assertTrue(!limitedGeneral.isRelevant());
        assertEquals(4.0,
                calculator.calculate(records, programme).getMajorGpa().orElseThrow(),
                0.000_001);
    }

    @Test
    void emptyRecordCollectionProducesEmptyGpa() {
        assertTrue(calculator.calculateOverall(List.of()).isEmpty());
    }
}
