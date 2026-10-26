package edu.academic.analysis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

/**
 * Exhaustively generates valid retake selections up to the configured limit.
 * Failed courses are mandatory and optional candidates retain input order.
 */
public final class RetakePlanner {
    public static final int DEFAULT_MAX_COURSES = 3;
    public static final double DEFAULT_PASS_GRADE = 60.0;

    private final WhatIfAnalyzer analyzer;
    private final GpaCalculator calculator;
    private int maxCourses;
    private double passGrade;

    public RetakePlanner() {
        this(new WhatIfAnalyzer(), DEFAULT_MAX_COURSES, DEFAULT_PASS_GRADE);
    }

    public RetakePlanner(WhatIfAnalyzer analyzer, int maxCourses, double passGrade) {
        this.analyzer = Objects.requireNonNull(analyzer, "analyzer must not be null");
        this.calculator = new GpaCalculator();
        setMaxCourses(maxCourses);
        setPassGrade(passGrade);
    }

    public RecommendationResult recommendOverall(
            Collection<AcademicRecord> records,
            double targetGpa,
            OptionalDouble expectedGrade) {
        return recommendOverall(records, targetGpa, analyzer.resolveExpectedGrade(expectedGrade));
    }

    public RecommendationResult recommendOverall(
            Collection<AcademicRecord> records, double targetGpa, double expectedGrade) {
        return recommendInternal(
                records, null, GpaScope.OVERALL, targetGpa, expectedGrade);
    }

    public RecommendationResult recommend(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            GpaScope scope,
            double targetGpa,
            OptionalDouble expectedGrade) {
        return recommend(
                records,
                programme,
                scope,
                targetGpa,
                analyzer.resolveExpectedGrade(expectedGrade));
    }

    public RecommendationResult recommend(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            GpaScope scope,
            double targetGpa,
            double expectedGrade) {
        return recommendInternal(records, programme, scope, targetGpa, expectedGrade);
    }

    public void setMaxCourses(int maxCourses) {
        if (maxCourses <= 0) {
            throw new IllegalArgumentException("maxCourses must be greater than zero");
        }
        this.maxCourses = maxCourses;
    }

    public void setPassGrade(double passGrade) {
        this.passGrade = AcademicRecord.requireGrade(passGrade);
    }

    public int getMaxCourses() {
        return maxCourses;
    }

    public double getPassGrade() {
        return passGrade;
    }

    public List<AcademicRecord> findFailedCourses(Collection<AcademicRecord> records) {
        return calculator.effectiveRecords(records).stream()
                .filter(record -> record.getGrade() < passGrade)
                .toList();
    }

    public List<AcademicRecord> findOptionalCourses(
            Collection<AcademicRecord> records, double expectedGrade) {
        return findOptionalCourses(
                records, null, GpaScope.OVERALL, expectedGrade);
    }

    public List<AcademicRecord> findOptionalCourses(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            GpaScope scope,
            double expectedGrade) {
        Objects.requireNonNull(scope, "scope must not be null");
        double resolved = AcademicRecord.requireGrade(expectedGrade);
        if (scope == GpaScope.MAJOR && programme == null) {
            throw new IllegalArgumentException("StudyProgramme is required for Major planning");
        }

        return calculator.effectiveRecords(records).stream()
                .filter(record -> record.getGrade() >= passGrade)
                .filter(record -> record.getGrade() < resolved)
                .filter(record -> scope == GpaScope.OVERALL || programme.isRelevant(record))
                .toList();
    }

    private RecommendationResult recommendInternal(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            GpaScope scope,
            double targetGpa,
            double expectedGrade) {
        validateTarget(targetGpa);
        Objects.requireNonNull(scope, "scope must not be null");
        double resolved = AcademicRecord.requireGrade(expectedGrade);
        if (scope == GpaScope.MAJOR && programme == null) {
            throw new IllegalArgumentException("StudyProgramme is required for Major planning");
        }

        List<AcademicRecord> failed = findFailedCourses(records);
        if (failed.size() > maxCourses) {
            throw new IllegalArgumentException(
                    "Constraint conflict: failed-course count " + failed.size()
                            + " exceeds maxCourses " + maxCourses);
        }
        if (!failed.isEmpty() && resolved < passGrade) {
            throw new IllegalArgumentException(
                    "expected retake grade must be at least passGrade when failed courses exist");
        }

        OptionalDouble baseline = currentGpa(records, programme, scope);
        if (failed.isEmpty()
                && baseline.isPresent()
                && baseline.getAsDouble() >= targetGpa) {
            return result(
                    RecommendationStatus.ALREADY_MET,
                    scope,
                    targetGpa,
                    resolved,
                    List.of());
        }

        List<AcademicRecord> optional = findOptionalCourses(
                records, programme, scope, resolved);
        int optionalSlots = maxCourses - failed.size();
        List<RetakeScenario> candidates = new ArrayList<>();

        for (int optionalCount = 0; optionalCount <= optionalSlots; optionalCount++) {
            collectPlans(
                    records,
                    programme,
                    scope,
                    resolved,
                    baseline,
                    failed,
                    optional,
                    optionalCount,
                    0,
                    new ArrayList<>(),
                    candidates);
        }

        List<RetakeScenario> qualifying = candidates.stream()
                .filter(plan -> plan.getProjectedGpa().isPresent())
                .filter(plan -> plan.getProjectedGpa().getAsDouble() >= targetGpa)
                .toList();
        if (!qualifying.isEmpty()) {
            return result(
                    RecommendationStatus.TARGET_REACHED,
                    scope,
                    targetGpa,
                    resolved,
                    qualifying);
        }

        RetakeScenario closest = candidates.stream()
                .sorted(closestPlanOrder())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No valid plan was generated"));
        return result(
                RecommendationStatus.NOT_REACHED_WITHIN_LIMIT,
                scope,
                targetGpa,
                resolved,
                List.of(closest));
    }

    private void collectPlans(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            GpaScope scope,
            double expectedGrade,
            OptionalDouble baseline,
            List<AcademicRecord> mandatory,
            List<AcademicRecord> optional,
            int requiredOptionalCount,
            int nextIndex,
            List<AcademicRecord> chosenOptional,
            List<RetakeScenario> candidates) {
        if (chosenOptional.size() == requiredOptionalCount) {
            List<AcademicRecord> selected = new ArrayList<>(mandatory);
            selected.addAll(chosenOptional);
            selected.sort(Comparator.comparing(AcademicRecord::getCourseCode));

            OptionalDouble projected = projectedGpa(
                    records, programme, scope, selected, expectedGrade);
            candidates.add(analyzer.createScenario(
                    List.copyOf(selected), scope, expectedGrade, baseline, projected));
            return;
        }

        int stillNeeded = requiredOptionalCount - chosenOptional.size();
        for (int index = nextIndex; index <= optional.size() - stillNeeded; index++) {
            chosenOptional.add(optional.get(index));
            collectPlans(
                    records,
                    programme,
                    scope,
                    expectedGrade,
                    baseline,
                    mandatory,
                    optional,
                    requiredOptionalCount,
                    index + 1,
                    chosenOptional,
                    candidates);
            chosenOptional.remove(chosenOptional.size() - 1);
        }
    }

    private OptionalDouble currentGpa(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            GpaScope scope) {
        return scope == GpaScope.OVERALL
                ? calculator.calculateOverall(records)
                : calculator.calculate(records, programme).getMajorGpa();
    }

    private OptionalDouble projectedGpa(
            Collection<AcademicRecord> records,
            StudyProgramme programme,
            GpaScope scope,
            List<AcademicRecord> selected,
            double expectedGrade) {
        return scope == GpaScope.OVERALL
                ? analyzer.simulateOverall(records, selected, expectedGrade)
                : analyzer.simulate(records, programme, selected, expectedGrade).getMajorGpa();
    }

    private RecommendationResult result(
            RecommendationStatus status,
            GpaScope scope,
            double targetGpa,
            double expectedGrade,
            List<RetakeScenario> plans) {
        return new RecommendationResult(
                status, scope, targetGpa, expectedGrade, maxCourses, passGrade, plans);
    }

    private void validateTarget(double targetGpa) {
        if (!Double.isFinite(targetGpa)
                || targetGpa < 0.0 || targetGpa > GpaCalculator.MAX_GPA) {
            throw new IllegalArgumentException("target GPA must be between 0.0 and 5.0");
        }
    }

    private Comparator<RetakeScenario> closestPlanOrder() {
        return Comparator.comparingDouble(
                        (RetakeScenario plan) -> plan.getProjectedGpa()
                                .orElse(Double.NEGATIVE_INFINITY))
                .reversed()
                .thenComparingInt(RetakeScenario::getCourseCount)
                .thenComparing(plan -> plan.getSelectedCourses().stream()
                        .map(AcademicRecord::getCourseCode)
                        .sorted()
                        .collect(java.util.stream.Collectors.joining(",")));
    }
}
