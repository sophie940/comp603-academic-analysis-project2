package edu.academic.analysis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * Performs immutable single-course and multi-course GPA simulations.
 */
public final class WhatIfAnalyzer {
    public static final double DEFAULT_EXPECTED_GRADE = 85.0;

    private final GpaCalculator calculator;
    private double defaultExpectedGrade;

    public WhatIfAnalyzer() {
        this(new GpaCalculator(), DEFAULT_EXPECTED_GRADE);
    }

    public WhatIfAnalyzer(GpaCalculator calculator, double defaultExpectedGrade) {
        this.calculator = Objects.requireNonNull(calculator, "calculator must not be null");
        setDefaultExpectedGrade(defaultExpectedGrade);
    }

    public double resolveExpectedGrade(OptionalDouble expectedGrade) {
        Objects.requireNonNull(expectedGrade, "expectedGrade must not be null");
        double resolved = expectedGrade.orElse(defaultExpectedGrade);
        return AcademicRecord.requireGrade(resolved);
    }

    public List<RetakeScenario> analyseOverall(
            Collection<AcademicRecord> records, OptionalDouble expectedGrade) {
        return analyseOverall(records, resolveExpectedGrade(expectedGrade));
    }

    public List<RetakeScenario> analyseOverall(
            Collection<AcademicRecord> records, double expectedGrade) {
        double resolved = AcademicRecord.requireGrade(expectedGrade);
        List<AcademicRecord> effective = calculator.effectiveRecords(records);
        OptionalDouble baseline = calculator.calculateOverall(records);
        List<RetakeScenario> scenarios = new ArrayList<>();
        for (AcademicRecord course : effective) {
            OptionalDouble projected = simulateOverall(records, List.of(course), resolved);
            scenarios.add(createScenario(
                    List.of(course), GpaScope.OVERALL, resolved, baseline, projected));
        }
        return List.copyOf(scenarios);
    }

    public List<RetakeScenario> analyseEach(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            GpaScope scope,
            OptionalDouble expectedGrade) {
        return analyseEach(records, programme, scope, resolveExpectedGrade(expectedGrade));
    }

    public List<RetakeScenario> analyseEach(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            GpaScope scope,
            double expectedGrade) {
        Objects.requireNonNull(scope, "scope must not be null");
        if (scope == GpaScope.OVERALL) {
            return analyseOverall(records, expectedGrade);
        }
        if (programme == null) {
            throw new IllegalArgumentException("StudyProgramme is required for Major analysis");
        }

        double resolved = AcademicRecord.requireGrade(expectedGrade);
        List<AcademicRecord> relevant = relevantEffectiveRecords(records, programme);
        OptionalDouble baseline = calculator.calculate(records, programme).getMajorGpa();
        List<RetakeScenario> scenarios = new ArrayList<>();
        for (AcademicRecord course : relevant) {
            OptionalDouble projected = simulate(
                    records, programme, List.of(course), resolved).getMajorGpa();
            scenarios.add(createScenario(
                    List.of(course), GpaScope.MAJOR, resolved, baseline, projected));
        }
        return List.copyOf(scenarios);
    }

    public OptionalDouble simulateOverall(
            Collection<AcademicRecord> records,
            Collection<AcademicRecord> selectedCourses,
            OptionalDouble expectedGrade) {
        return simulateOverall(records, selectedCourses, resolveExpectedGrade(expectedGrade));
    }

    public OptionalDouble simulateOverall(
            Collection<AcademicRecord> records,
            Collection<AcademicRecord> selectedCourses,
            double expectedGrade) {
        return calculator.calculateOverall(
                createSimulatedAttempts(records, selectedCourses, expectedGrade));
    }

    public GpaSummary simulate(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            Collection<AcademicRecord> selectedCourses,
            OptionalDouble expectedGrade) {
        return simulate(
                records, programme, selectedCourses, resolveExpectedGrade(expectedGrade));
    }

    public GpaSummary simulate(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            Collection<AcademicRecord> selectedCourses,
            double expectedGrade) {
        if (programme == null) {
            throw new IllegalArgumentException("StudyProgramme is required for Major simulation");
        }
        return calculator.calculate(
                createSimulatedAttempts(records, selectedCourses, expectedGrade), programme);
    }

    public double getDefaultExpectedGrade() {
        return defaultExpectedGrade;
    }

    public void setDefaultExpectedGrade(double defaultExpectedGrade) {
        this.defaultExpectedGrade = AcademicRecord.requireGrade(defaultExpectedGrade);
    }

    RetakeScenario createScenario(
            List<AcademicRecord> selectedCourses,
            GpaScope scope,
            double expectedGrade,
            OptionalDouble baseline,
            OptionalDouble projected) {
        OptionalDouble improvement = baseline.isPresent() && projected.isPresent()
                ? OptionalDouble.of(projected.getAsDouble() - baseline.getAsDouble())
                : OptionalDouble.empty();
        return new RetakeScenario(
                selectedCourses, scope, expectedGrade, baseline, projected, improvement);
    }

    private List<AcademicRecord> createSimulatedAttempts(
            Collection<AcademicRecord> records,
            Collection<AcademicRecord> selectedCourses,
            double expectedGrade) {
        Objects.requireNonNull(records, "records must not be null");
        Objects.requireNonNull(selectedCourses, "selectedCourses must not be null");
        double resolved = AcademicRecord.requireGrade(expectedGrade);

        List<AcademicRecord> effective = calculator.effectiveRecords(records);
        java.util.Map<String, AcademicRecord> effectiveByCode = effective.stream()
                .collect(java.util.stream.Collectors.toMap(
                        AcademicRecord::getCourseCode,
                        record -> record,
                        (first, ignored) -> first,
                        java.util.LinkedHashMap::new));

        List<AcademicRecord> simulated = new ArrayList<>(records);
        Set<String> selectedCodes = new HashSet<>();
        for (AcademicRecord selected : selectedCourses) {
            if (selected == null) {
                throw new IllegalArgumentException("selectedCourses must not contain null elements");
            }
            if (!selectedCodes.add(selected.getCourseCode())) {
                throw new IllegalArgumentException(
                        "Duplicate selected course code " + selected.getCourseCode());
            }
            AcademicRecord original = effectiveByCode.get(selected.getCourseCode());
            if (original == null) {
                throw new IllegalArgumentException(
                        "Selected course is not present in academic records: "
                                + selected.getCourseCode());
            }
            double effectiveRetakeGrade = Math.max(original.getGrade(), resolved);
            simulated.add(original.withGrade(effectiveRetakeGrade));
        }
        return simulated;
    }

    private List<AcademicRecord> relevantEffectiveRecords(
            Collection<AcademicRecord> records, StudyProgramme programme) {
        return calculator.effectiveRecords(records).stream()
                .filter(programme::isRelevant)
                .toList();
    }
}
