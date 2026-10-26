package edu.academic.analysis;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * A report for one selected GPA scope.
 */
public final class AnalysisReport {
    private final OptionalDouble currentGpa;
    private final List<RetakeScenario> singleCourseScenarios;
    private final Optional<RecommendationResult> recommendation;

    public AnalysisReport(
            OptionalDouble currentGpa,
            List<RetakeScenario> singleCourseScenarios,
            Optional<RecommendationResult> recommendation) {
        this.currentGpa = Objects.requireNonNull(currentGpa, "currentGpa must not be null");
        Objects.requireNonNull(singleCourseScenarios, "singleCourseScenarios must not be null");
        if (singleCourseScenarios.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "singleCourseScenarios must not contain null elements");
        }
        if (singleCourseScenarios.stream()
                .anyMatch(scenario -> scenario.getCourseCount() != 1)) {
            throw new IllegalArgumentException(
                    "singleCourseScenarios must each contain exactly one course");
        }
        this.singleCourseScenarios = List.copyOf(singleCourseScenarios);
        this.recommendation = Objects.requireNonNull(
                recommendation, "recommendation must not be null");
    }

    public OptionalDouble getCurrentGpa() {
        return currentGpa;
    }

    public List<RetakeScenario> getSingleCourseScenarios() {
        return singleCourseScenarios;
    }

    public Optional<RecommendationResult> getRecommendation() {
        return recommendation;
    }
}
