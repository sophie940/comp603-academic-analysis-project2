package edu.academic.analysis;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

/**
 * Optional plain-text exporter for a completed analysis report.
 */
public final class AnalysisReportExporter {

    public void export(Path path, AnalysisReport report) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        if (report == null) {
            throw new IllegalArgumentException("report must not be null");
        }
        createParentDirectories(path);

        try (BufferedWriter writer = Files.newBufferedWriter(
                path, StandardCharsets.UTF_8)) {
            writeLine(writer, "INTELLIGENT ACADEMIC PERFORMANCE ANALYSIS");
            writeLine(writer, "Current GPA: " + formatGpa(report.getCurrentGpa()));
            writeLine(writer, "GPA scope: " + reportScope(report));
            writer.newLine();

            writeSingleCourseTable(writer, report.getSingleCourseScenarios());
            writer.newLine();
            writeRecommendation(writer, report);
        }
    }

    private void writeSingleCourseTable(
            BufferedWriter writer, List<RetakeScenario> scenarios) throws IOException {
        writeLine(writer, "SINGLE-COURSE WHAT-IF RESULTS");
        writeLine(writer,
                "Course | Original Grade | Expected Retake Grade | Simulated Grade | Baseline GPA"
                        + " | Projected GPA | GPA Improvement");
        for (RetakeScenario scenario : scenarios) {
            AcademicRecord course = scenario.getSelectedCourses().get(0);
            writeLine(writer, String.join(" | ",
                    course.getCourseCode() + " " + course.getCourseName(),
                    formatNumber(course.getGrade()),
                    formatNumber(scenario.getExpectedGrade()),
                    formatNumber(Math.max(course.getGrade(), scenario.getExpectedGrade())),
                    formatGpa(scenario.getBaselineGpa()),
                    formatGpa(scenario.getProjectedGpa()),
                    formatGpa(scenario.getImprovement())));
        }
        if (scenarios.isEmpty()) {
            writeLine(writer, "No single-course scenarios available.");
        }
    }

    private void writeRecommendation(BufferedWriter writer, AnalysisReport report)
            throws IOException {
        if (report.getRecommendation().isEmpty()) {
            writeLine(writer, "RECOMMENDATION: Not requested");
            return;
        }

        RecommendationResult result = report.getRecommendation().get();
        writeLine(writer, "RECOMMENDATION STATUS: " + result.getStatus());
        writeLine(writer,
                "Selected Courses | Course Count | Projected GPA | Target Scope"
                        + " | Target GPA | Expected Retake Grade | maxCourses");

        for (RetakeScenario plan : result.getPlans()) {
            String selectedCourses = plan.getSelectedCourses().stream()
                    .map(course -> String.format(Locale.ROOT, "%s(%.2f->%.2f)",
                            course.getCourseCode(),
                            course.getGrade(),
                            Math.max(course.getGrade(), result.getExpectedGrade())))
                    .collect(Collectors.joining(", "));
            if (selectedCourses.isEmpty()) {
                selectedCourses = "(no eligible courses)";
            }
            writeLine(writer, String.join(" | ",
                    selectedCourses,
                    Integer.toString(plan.getCourseCount()),
                    formatGpa(plan.getProjectedGpa()),
                    result.getScope().name(),
                    formatGpa(OptionalDouble.of(result.getTargetGpa())),
                    formatNumber(result.getExpectedGrade()),
                    Integer.toString(result.getMaxCourses())));
        }

        if (result.getStatus() == RecommendationStatus.ALREADY_MET) {
            writeLine(writer, "Target GPA is already met and there are no failed courses.");
        } else if (result.getStatus() == RecommendationStatus.NOT_REACHED_WITHIN_LIMIT) {
            writeLine(writer,
                    "Target GPA was not reached, but the closest valid plan is shown.");
            writeLine(writer, "Target GPA: "
                    + formatGpa(OptionalDouble.of(result.getTargetGpa())));
            writeLine(writer, "Closest Projected GPA: "
                    + formatGpa(result.getClosestProjectedGpa()));
            writeLine(writer, "Gap/Difference: " + formatGpa(result.getGapToTarget()));
        }
    }

    private void createParentDirectories(Path path) throws IOException {
        Path absoluteParent = path.toAbsolutePath().getParent();
        if (absoluteParent != null) {
            Files.createDirectories(absoluteParent);
        }
    }

    private String reportScope(AnalysisReport report) {
        if (!report.getSingleCourseScenarios().isEmpty()) {
            return report.getSingleCourseScenarios().get(0).getScope().name();
        }
        return report.getRecommendation()
                .map(result -> result.getScope().name())
                .orElse("N/A");
    }

    private String formatGpa(OptionalDouble value) {
        return value.isPresent()
                ? String.format(Locale.ROOT, "%.3f", value.getAsDouble()) : "N/A";
    }

    private String formatNumber(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private void writeLine(BufferedWriter writer, String value) throws IOException {
        writer.write(value);
        writer.newLine();
    }
}
