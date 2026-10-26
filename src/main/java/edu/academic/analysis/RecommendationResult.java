package edu.academic.analysis;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

/**
 * Retake planning outcome and the qualifying plans, if any.
 */
public final class RecommendationResult {
    private final RecommendationStatus status;
    private final GpaScope scope;
    private final double targetGpa;
    private final double expectedGrade;
    private final int maxCourses;
    private final double passGrade;
    private final List<RetakeScenario> plans;

    public RecommendationResult(
            RecommendationStatus status,
            GpaScope scope,
            double targetGpa,
            double expectedGrade,
            int maxCourses,
            double passGrade,
            List<RetakeScenario> plans) {
        if (!Double.isFinite(targetGpa)
                || targetGpa < 0.0 || targetGpa > GpaCalculator.MAX_GPA) {
            throw new IllegalArgumentException("targetGpa must be between 0.0 and 5.0");
        }
        AcademicRecord.requireGrade(expectedGrade);
        AcademicRecord.requireGrade(passGrade);
        if (maxCourses <= 0) {
            throw new IllegalArgumentException("maxCourses must be greater than zero");
        }
        Objects.requireNonNull(plans, "plans must not be null");
        if (plans.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("plans must not contain null elements");
        }

        this.status = Objects.requireNonNull(status, "status must not be null");
        this.scope = Objects.requireNonNull(scope, "scope must not be null");
        this.targetGpa = targetGpa;
        this.expectedGrade = expectedGrade;
        this.maxCourses = maxCourses;
        this.passGrade = passGrade;
        this.plans = plans.stream()
                .sorted(planOrder())
                .toList();
    }

    public RecommendationStatus getStatus() {
        return status;
    }

    public GpaScope getScope() {
        return scope;
    }

    public double getTargetGpa() {
        return targetGpa;
    }

    public double getExpectedGrade() {
        return expectedGrade;
    }

    public int getMaxCourses() {
        return maxCourses;
    }

    public double getPassGrade() {
        return passGrade;
    }

    public List<RetakeScenario> getPlans() {
        return plans;
    }

    public OptionalDouble getClosestProjectedGpa() {
        return plans.stream()
                .map(RetakeScenario::getProjectedGpa)
                .filter(OptionalDouble::isPresent)
                .mapToDouble(OptionalDouble::getAsDouble)
                .max();
    }

    public OptionalDouble getGapToTarget() {
        OptionalDouble closest = getClosestProjectedGpa();
        return closest.isPresent()
                ? OptionalDouble.of(Math.max(0.0, targetGpa - closest.getAsDouble()))
                : OptionalDouble.empty();
    }

    private static Comparator<RetakeScenario> planOrder() {
        return Comparator.comparingInt(RetakeScenario::getCourseCount)
                .thenComparing(Comparator.comparingDouble(
                        (RetakeScenario plan) -> plan.getProjectedGpa()
                                .orElse(Double.NEGATIVE_INFINITY)).reversed())
                .thenComparing(RecommendationResult::courseCodeKey);
    }

    private static String courseCodeKey(RetakeScenario plan) {
        return plan.getSelectedCourses().stream()
                .map(AcademicRecord::getCourseCode)
                .sorted()
                .collect(Collectors.joining(","));
    }
}
