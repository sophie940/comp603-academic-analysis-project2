package edu.academic.analysis;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * The result of simulating one or more selected courses at one expected grade.
 */
public final class RetakeScenario {
    private final List<AcademicRecord> selectedCourses;
    private final GpaScope scope;
    private final double expectedGrade;
    private final OptionalDouble baselineGpa;
    private final OptionalDouble projectedGpa;
    private final OptionalDouble improvement;

    public RetakeScenario(
            List<AcademicRecord> selectedCourses,
            GpaScope scope,
            double expectedGrade,
            OptionalDouble baselineGpa,
            OptionalDouble projectedGpa,
            OptionalDouble improvement) {
        Objects.requireNonNull(selectedCourses, "selectedCourses must not be null");
        if (selectedCourses.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("selectedCourses must not contain null elements");
        }
        ensureUniqueCourses(selectedCourses);
        AcademicRecord.requireGrade(expectedGrade);

        this.selectedCourses = List.copyOf(selectedCourses);
        this.scope = Objects.requireNonNull(scope, "scope must not be null");
        this.expectedGrade = expectedGrade;
        this.baselineGpa = Objects.requireNonNull(baselineGpa, "baselineGpa must not be null");
        this.projectedGpa = Objects.requireNonNull(projectedGpa, "projectedGpa must not be null");
        this.improvement = Objects.requireNonNull(improvement, "improvement must not be null");
    }

    public List<AcademicRecord> getSelectedCourses() {
        return selectedCourses;
    }

    public int getCourseCount() {
        return selectedCourses.size();
    }

    public GpaScope getScope() {
        return scope;
    }

    public double getExpectedGrade() {
        return expectedGrade;
    }

    public OptionalDouble getBaselineGpa() {
        return baselineGpa;
    }

    public OptionalDouble getProjectedGpa() {
        return projectedGpa;
    }

    public OptionalDouble getImprovement() {
        return improvement;
    }

    private void ensureUniqueCourses(List<AcademicRecord> courses) {
        Set<String> codes = new HashSet<>();
        for (AcademicRecord course : courses) {
            if (!codes.add(course.getCourseCode())) {
                throw new IllegalArgumentException(
                        "A scenario cannot contain duplicate course code "
                                + course.getCourseCode());
            }
        }
    }
}
