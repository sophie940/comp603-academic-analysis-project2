package edu.academic.analysis.service;

import edu.academic.analysis.AnalysisReport;
import edu.academic.analysis.RecommendationResult;
import java.util.OptionalDouble;

/** The report owns the single authoritative baseline and recommendation. */
public record GeneratedPlanBundle(AnalysisReport report) {
    public GeneratedPlanBundle {
        if (report == null || report.getRecommendation().isEmpty()) {
            throw new IllegalArgumentException("A generated report must contain a recommendation");
        }
    }

    public RecommendationResult recommendation() {
        return report.getRecommendation().orElseThrow();
    }

    public OptionalDouble baselineGpa() {
        return report.getCurrentGpa();
    }
}
