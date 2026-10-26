package edu.academic.analysis;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * Console user interface and session state for both supported workflows.
 */
public final class AcademicAnalysisCUI {
    private static final Path DEFAULT_RECORDS_PATH =
            Path.of("samples", "academic-records.csv");
    private static final Path DEFAULT_PROGRAMME_PATH =
            Path.of("samples", "study-programme.xlsx");

    private final Scanner scanner;
    private final PrintStream output;
    private final boolean interactive;
    private final AcademicRecordCsvImporter recordImporter;
    private final ProgrammeXlsxImporter xlsxImporter;
    private final ProgrammePdfImporter pdfImporter;
    private final AcademicRecordFileStore recordStore;
    private final AnalysisReportExporter reportExporter;
    private final GpaCalculator calculator;
    private final WhatIfAnalyzer analyzer;
    private final RetakePlanner planner;

    private List<AcademicRecord> academicRecords;
    private Optional<StudyProgramme> studyProgramme;
    private Optional<AnalysisReport> lastReport;

    public AcademicAnalysisCUI() {
        this(System.in, new PrintStream(System.out, true, StandardCharsets.UTF_8));
    }

    public AcademicAnalysisCUI(InputStream input, PrintStream output) {
        if (input == null || output == null) {
            throw new IllegalArgumentException("input and output must not be null");
        }
        this.scanner = new Scanner(input, StandardCharsets.UTF_8);
        this.output = output;
        this.interactive = input == System.in;
        this.recordImporter = new AcademicRecordCsvImporter();
        this.xlsxImporter = new ProgrammeXlsxImporter();
        this.pdfImporter = new ProgrammePdfImporter();
        this.recordStore = new AcademicRecordFileStore();
        this.reportExporter = new AnalysisReportExporter();
        this.calculator = new GpaCalculator();
        this.analyzer = new WhatIfAnalyzer();
        this.planner = new RetakePlanner(
                analyzer,
                RetakePlanner.DEFAULT_MAX_COURSES,
                RetakePlanner.DEFAULT_PASS_GRADE);
        this.academicRecords = new ArrayList<>();
        this.studyProgramme = Optional.empty();
        this.lastReport = Optional.empty();
    }

    public void run() {
        printWelcome();
        if (!runStartupInputFlow()) {
            output.println("Goodbye.");
            return;
        }

        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Select an option: ");
            if (choice == null) {
                break;
            }

            try {
                running = executeChoice(choice.trim());
            } catch (IOException exception) {
                output.println("File operation failed: " + exception.getMessage());
            } catch (IllegalArgumentException exception) {
                output.println("Invalid input: " + exception.getMessage());
            }
            if (interactive && running) {
                readLine("Press Enter to return to the main menu... ");
            }
            output.println();
        }
        output.println("Goodbye.");
    }

    private boolean runStartupInputFlow() {
        if (!collectRequiredAcademicRecords()) {
            return false;
        }
        return collectOptionalStudyProgramme();
    }

    private boolean collectRequiredAcademicRecords() {
        while (academicRecords.isEmpty()) {
            output.println("Step 1: Academic Records (required)");
            output.println("1. Enter an academic record manually");
            output.println("2. Import academic records from CSV");
            output.println("   Default file: " + DEFAULT_RECORDS_PATH);
            output.println("0. Exit");
            String choice = readLine("Select an option: ");
            if (choice == null || choice.trim().equals("0")) {
                return false;
            }
            try {
                switch (choice.trim()) {
                    case "1" -> {
                        enterAcademicRecord();
                        while (true) {
                            output.println();
                            output.println("1. Add another academic record");
                            output.println("2. Continue to Step 2");
                            String next = readLine("Select the next step: ");
                            if (next == null || next.trim().equals("2")) {
                                return true;
                            }
                            if (next.trim().equals("1")) {
                                enterAcademicRecord();
                            } else {
                                output.println("Invalid option. Enter 1 or 2.");
                            }
                        }
                    }
                    case "2" -> importAcademicRecords();
                    default -> output.println("Invalid option. Enter 0, 1 or 2.");
                }
            } catch (IllegalArgumentException exception) {
                output.println("Invalid input: " + exception.getMessage());
            }
            output.println();
        }
        return true;
    }

    private boolean collectOptionalStudyProgramme() {
        while (true) {
            output.println("Step 2: Study Programme (optional)");
            output.println("1. Import a study programme from XLSX");
            output.println("   Default file: " + DEFAULT_PROGRAMME_PATH);
            output.println("2. Import a study programme from PDF (not available in this release)");
            output.println("3. Skip and continue with Overall analysis");
            output.println("0. Exit");
            String choice = readLine("Select an option: ");
            if (choice == null || choice.trim().equals("0")) {
                return false;
            }
            switch (choice.trim()) {
                case "1" -> {
                    importProgrammeXlsx();
                    output.println();
                    return true;
                }
                case "2" -> importProgrammePdf();
                case "3" -> {
                    output.println("Study programme skipped. Overall analysis is available.");
                    output.println();
                    return true;
                }
                default -> output.println("Invalid option. Enter 0, 1, 2 or 3.");
            }
            output.println();
        }
    }

    private boolean executeChoice(String choice) throws IOException {
        return switch (choice) {
            case "1" -> {
                enterAcademicRecord();
                yield true;
            }
            case "2" -> {
                importAcademicRecords();
                yield true;
            }
            case "3" -> {
                importProgrammeXlsx();
                yield true;
            }
            case "4" -> {
                importProgrammePdf();
                yield true;
            }
            case "5" -> {
                viewOverallGpa();
                yield true;
            }
            case "6" -> {
                viewMajorGpa();
                yield true;
            }
            case "7" -> {
                runOverallWhatIf();
                yield true;
            }
            case "8" -> {
                runMajorWhatIf();
                yield true;
            }
            case "9" -> {
                runOverallPlanning();
                yield true;
            }
            case "10" -> {
                runMajorPlanning();
                yield true;
            }
            case "11" -> {
                saveOriginalRecords();
                yield true;
            }
            case "12" -> {
                exportLastReport();
                yield true;
            }
            case "13" -> {
                configurePlanningSettings();
                yield true;
            }
            case "0" -> false;
            default -> {
                output.println("Unknown option. Enter a number shown in the menu.");
                yield true;
            }
        };
    }

    private void enterAcademicRecord() {
        String code = requireConsoleInput("Course code: ");
        String name = requireConsoleInput("Course name: ");
        double credits = readRequiredDouble("Credits: ");
        double grade = readRequiredDouble("Grade (0-100): ");
        AcademicRecord record = new AcademicRecord(code, name, credits, grade);
        validateNewAttempt(record);
        academicRecords.add(record);
        lastReport = Optional.empty();
        output.println("Academic record added. Total original attempts: "
                + academicRecords.size());
    }

    private void importAcademicRecords() {
        while (true) {
            Path path = readPathWithDefault(
                    "CSV path [default: samples/academic-records.csv]: ",
                    DEFAULT_RECORDS_PATH);
            try {
                academicRecords = new ArrayList<>(recordImporter.importFile(path));
                lastReport = Optional.empty();
                output.println("Imported " + academicRecords.size() + " original academic record(s).");
                return;
            } catch (IOException | IllegalArgumentException exception) {
                output.println("CSV import failed: " + exception.getMessage());
                output.println("Enter a valid CSV path and try again.");
            }
        }
    }

    private void importProgrammeXlsx() {
        while (true) {
            Path path = readPathWithDefault(
                    "XLSX path [default: samples/study-programme.xlsx]: ",
                    DEFAULT_PROGRAMME_PATH);
            try {
                StudyProgramme imported = xlsxImporter.importFile(path);
                studyProgramme = Optional.of(imported);
                lastReport = Optional.empty();
                long relevantCourseCount = imported.getCourses().stream()
                        .filter(ProgrammeCourse::isRelevant)
                        .count();
                output.println("Imported study programme: " + imported.getCourses().size()
                        + " course(s), including " + relevantCourseCount + " Major/Relevant course(s).");
                return;
            } catch (IOException | IllegalArgumentException exception) {
                output.println("XLSX import failed: " + exception.getMessage());
                output.println("Enter a valid XLSX path and try again.");
            }
        }
    }

    private void importProgrammePdf() {
        output.println("PDF import is not implemented in this release.");
        output.println("Please use an XLSX file in the required format.");
    }

    private void viewOverallGpa() {
        ensureRecordsAvailable();
        output.println();
        output.println("================ Overall GPA Result ================");
        output.println("Overall GPA: " + formatGpa(calculator.calculateOverall(academicRecords)));
        output.println("=====================================================");
    }

    private void viewMajorGpa() {
        ensureRecordsAvailable();
        StudyProgramme programme = requireProgramme("view Major GPA");
        GpaSummary summary = calculator.calculate(academicRecords, programme);
        output.println();
        output.println("=========== Major/Relevant GPA Result ===============");
        output.println("Major/Relevant-course GPA: " + formatGpa(summary.getMajorGpa()));
        output.println("=====================================================");
    }

    private void runOverallWhatIf() {
        ensureRecordsAvailable();
        double expected = analyzer.resolveExpectedGrade(readExpectedGrade());
        List<RetakeScenario> scenarios = analyzer.analyseOverall(academicRecords, expected);
        OptionalDouble current = calculator.calculateOverall(academicRecords);
        displayAnalysisHeader(current, GpaScope.OVERALL, expected, OptionalDouble.empty());
        displaySingleCourseTable(scenarios);
        lastReport = Optional.of(new AnalysisReport(current, scenarios, Optional.empty()));
    }

    private void runMajorWhatIf() {
        ensureRecordsAvailable();
        StudyProgramme programme = requireProgramme("perform Major What-if Analysis");
        double expected = analyzer.resolveExpectedGrade(readExpectedGrade());
        List<RetakeScenario> scenarios = analyzer.analyseEach(
                academicRecords, programme, GpaScope.MAJOR, expected);
        OptionalDouble current = calculator.calculate(academicRecords, programme).getMajorGpa();
        displayAnalysisHeader(current, GpaScope.MAJOR, expected, OptionalDouble.empty());
        displaySingleCourseTable(scenarios);
        lastReport = Optional.of(new AnalysisReport(current, scenarios, Optional.empty()));
    }

    private void runOverallPlanning() {
        ensureRecordsAvailable();
        double target = readTargetGpa();
        OptionalDouble expected = readExpectedGrade();
        double resolvedExpected = analyzer.resolveExpectedGrade(expected);
        List<RetakeScenario> scenarios = analyzer.analyseOverall(
                academicRecords, resolvedExpected);
        RecommendationResult recommendation = planner.recommendOverall(
                academicRecords, target, resolvedExpected);
        OptionalDouble current = calculator.calculateOverall(academicRecords);
        displayAnalysisHeader(
                current, GpaScope.OVERALL, resolvedExpected, OptionalDouble.of(target));
        displaySingleCourseTable(scenarios);
        displayRecommendationTable(recommendation);
        lastReport = Optional.of(new AnalysisReport(
                current, scenarios, Optional.of(recommendation)));
    }

    private void runMajorPlanning() {
        ensureRecordsAvailable();
        StudyProgramme programme = requireProgramme("perform Major Retake Planning");
        double target = readTargetGpa();
        OptionalDouble expected = readExpectedGrade();
        double resolvedExpected = analyzer.resolveExpectedGrade(expected);
        List<RetakeScenario> scenarios = analyzer.analyseEach(
                academicRecords, programme, GpaScope.MAJOR, resolvedExpected);
        RecommendationResult recommendation = planner.recommend(
                academicRecords,
                programme,
                GpaScope.MAJOR,
                target,
                resolvedExpected);
        OptionalDouble current = calculator.calculate(
                academicRecords, programme).getMajorGpa();
        displayAnalysisHeader(
                current, GpaScope.MAJOR, resolvedExpected, OptionalDouble.of(target));
        displaySingleCourseTable(scenarios);
        displayRecommendationTable(recommendation);
        lastReport = Optional.of(new AnalysisReport(
                current, scenarios, Optional.of(recommendation)));
    }

    private void saveOriginalRecords() throws IOException {
        ensureRecordsAvailable();
        output.println("Example: E:\\Downloads\\saved-records.csv");
        Path path = readOutputFilePath("Enter the complete CSV file path: ", ".csv");
        recordStore.save(path, academicRecords);
        output.println("Saved " + academicRecords.size()
                + " original academic record(s) to " + path.toAbsolutePath());
    }

    private void exportLastReport() throws IOException {
        AnalysisReport report = lastReport.orElseThrow(() -> new IllegalArgumentException(
                "No current report is available. Run What-if Analysis or Retake Planning first."));
        output.println("Example: E:\\Downloads\\analysis-report.txt");
        Path path = readOutputFilePath("Enter the complete report file path: ", ".txt");
        reportExporter.export(path, report);
        output.println("Analysis report exported to " + path.toAbsolutePath());
    }

    private void configurePlanningSettings() {
        output.printf(Locale.ROOT,
                "Current settings: Pass grade=%.2f, Expected retake grade=%.2f, "
                        + "Maximum retake courses=%d%n",
                planner.getPassGrade(),
                analyzer.getDefaultExpectedGrade(),
                planner.getMaxCourses());
        output.println("Note: Expected retake grade is the assumed grade after retaking a course; "
                + "it is not the Target GPA.");

        String passInput = requireConsoleInput(
                "Pass grade (default 60, blank keeps the current value): ");
        String expectedInput = requireConsoleInput(
                "Expected retake grade (default 85, blank keeps the current value): ");
        String maxInput = requireConsoleInput(
                "Maximum retake courses (default 3, blank keeps the current value): ");

        double newPass = passInput.isBlank()
                ? planner.getPassGrade() : parseDouble(passInput, "pass grade");
        double newExpected = expectedInput.isBlank()
                ? analyzer.getDefaultExpectedGrade()
                : parseDouble(expectedInput, "default expected retake grade");
        int newMax = maxInput.isBlank()
                ? planner.getMaxCourses() : parseInteger(maxInput, "maximum retake courses");

        AcademicRecord.requireGrade(newPass);
        AcademicRecord.requireGrade(newExpected);
        if (newMax <= 0) {
            throw new IllegalArgumentException("maxCourses must be greater than zero");
        }
        planner.setPassGrade(newPass);
        analyzer.setDefaultExpectedGrade(newExpected);
        planner.setMaxCourses(newMax);
        lastReport = Optional.empty();
        output.println("Settings updated.");
    }

    private void displaySingleCourseTable(List<RetakeScenario> scenarios) {
        output.println();
        output.println("Single-course What-if results");
        output.printf("%-25s %9s %9s %10s %12s %12s %12s%n",
                "Course", "Original", "Expected", "Simulated",
                "Baseline GPA", "Projected GPA", "Improvement");
        output.println("-".repeat(101));
        for (RetakeScenario scenario : scenarios) {
            AcademicRecord course = scenario.getSelectedCourses().get(0);
            double simulatedGrade = Math.max(course.getGrade(), scenario.getExpectedGrade());
            output.printf(Locale.ROOT, "%-25s %9.2f %9.2f %10.2f %12s %12s %12s%n",
                    truncate(course.getCourseCode() + " " + course.getCourseName(), 25),
                    course.getGrade(),
                    scenario.getExpectedGrade(),
                    simulatedGrade,
                    formatGpa(scenario.getBaselineGpa()),
                    formatGpa(scenario.getProjectedGpa()),
                    formatGpa(scenario.getImprovement()));
        }
        if (scenarios.isEmpty()) {
            output.println("No courses are available for this scope.");
        }
    }

    private void displayRecommendationTable(RecommendationResult result) {
        output.println();
        output.println("Recommendation status: " + result.getStatus());
        for (int index = 0; index < result.getPlans().size(); index++) {
            RetakeScenario plan = result.getPlans().get(index);
            String courseCodes = plan.getSelectedCourses().stream()
                    .map(AcademicRecord::getCourseCode)
                    .collect(Collectors.joining(", "));
            String courseNames = plan.getSelectedCourses().stream()
                    .map(AcademicRecord::getCourseName)
                    .collect(Collectors.joining(", "));
            OptionalDouble projected = plan.getProjectedGpa();

            output.println();
            output.println("Plan " + (index + 1));
            output.println("Courses: " + (courseCodes.isEmpty() ? "(none)" : courseCodes));
            output.println("Course names: " + (courseNames.isEmpty() ? "(none)" : courseNames));
            output.println("Course count: " + plan.getCourseCount());
            output.printf(Locale.ROOT, "Target GPA: %.3f%n", result.getTargetGpa());
            output.printf(Locale.ROOT, "Expected retake grade: %.2f%n",
                    result.getExpectedGrade());
            output.println("Projected GPA: " + formatGpa(projected));
            output.println("Gap: " + formatDifference(projected, result.getTargetGpa()));
            output.println("Status: " + result.getStatus());
        }
        if (result.getStatus() == RecommendationStatus.ALREADY_MET) {
            output.println("Target GPA is already met and there are no failed courses.");
        } else if (result.getStatus() == RecommendationStatus.NOT_REACHED_WITHIN_LIMIT) {
            output.println("Target GPA was not reached, but the closest valid plan is shown.");
            output.println("Closest Projected GPA: "
                    + formatGpa(result.getClosestProjectedGpa()));
            output.println("Gap/Difference: " + formatGpa(result.getGapToTarget()));
        }
    }

    private void displayAnalysisHeader(
            OptionalDouble currentGpa,
            GpaScope scope,
            double expectedGrade,
            OptionalDouble targetGpa) {
        output.println();
        output.println("Current GPA: " + formatGpa(currentGpa));
        output.println("GPA scope: " + scope);
        output.printf(Locale.ROOT, "Expected Retake Grade: %.2f%n", expectedGrade);
        if (targetGpa.isPresent()) {
            output.printf(Locale.ROOT, "Target GPA: %.3f%n", targetGpa.getAsDouble());
        }
    }

    private OptionalDouble readExpectedGrade() {
        String input = requireConsoleInput(String.format(Locale.ROOT,
                "Expected retake grade (blank uses %.2f): ",
                analyzer.getDefaultExpectedGrade()));
        if (input.isBlank()) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(parseDouble(input, "expected retake grade"));
    }

    private double readTargetGpa() {
        double target = readRequiredDouble("Target GPA (0.0-5.0): ");
        if (!Double.isFinite(target) || target < 0.0 || target > GpaCalculator.MAX_GPA) {
            throw new IllegalArgumentException("target GPA must be between 0.0 and 5.0");
        }
        return target;
    }

    private StudyProgramme requireProgramme(String action) {
        return studyProgramme.orElseThrow(() -> new IllegalArgumentException(
                "This Major/Relevant function requires a StudyProgramme. Import an XLSX study programme first."));
    }

    private void ensureRecordsAvailable() {
        if (academicRecords.isEmpty()) {
            throw new IllegalArgumentException(
                    "No academic records are available. Enter or import records first.");
        }
    }

    private void validateNewAttempt(AcademicRecord candidate) {
        academicRecords.stream()
                .filter(existing -> existing.getCourseCode().equals(candidate.getCourseCode()))
                .findFirst()
                .ifPresent(existing -> {
                    if (!existing.getCourseName().equals(candidate.getCourseName())
                            || Double.compare(
                                    existing.getCredits(), candidate.getCredits()) != 0) {
                        throw new IllegalArgumentException(
                                "duplicate course code must use the same course name and credits");
                    }
                });
    }

    private Path readPath(String prompt) {
        try {
            return Path.of(requireNonBlankConsoleInput(prompt));
        } catch (InvalidPathException exception) {
            throw new IllegalArgumentException("invalid file path", exception);
        }
    }

    private Path readPathWithDefault(String prompt, Path defaultPath) {
        String input = requireConsoleInput(prompt);
        if (input.isBlank()) {
            return defaultPath;
        }
        try {
            return Path.of(input);
        } catch (InvalidPathException exception) {
            throw new IllegalArgumentException("invalid file path", exception);
        }
    }

    private Path readOutputFilePath(String prompt, String requiredExtension) {
        Path path = readPath(prompt);
        validateOutputFilePath(path, requiredExtension);
        return path;
    }

    static void validateOutputFilePath(Path path, String requiredExtension) {
        if (path == null) {
            throw new IllegalArgumentException("file path cannot be empty");
        }
        if (!path.isAbsolute()) {
            throw new IllegalArgumentException("enter a complete absolute path including a file name");
        }
        if (Files.exists(path) && Files.isDirectory(path)) {
            throw new IllegalArgumentException("a folder is not enough; enter the complete file path");
        }
        Path fileName = path.getFileName();
        if (fileName == null
                || !fileName.toString().toLowerCase(Locale.ROOT)
                        .endsWith(requiredExtension.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException(
                    "the file path must end with " + requiredExtension);
        }
    }

    private double readRequiredDouble(String prompt) {
        return parseDouble(requireNonBlankConsoleInput(prompt), prompt.replace(":", ""));
    }

    private double parseDouble(String value, String fieldName) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(fieldName + " must be numeric", exception);
        }
    }

    private int parseInteger(String value, String fieldName) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(fieldName + " must be an integer", exception);
        }
    }

    private String requireNonBlankConsoleInput(String prompt) {
        String value = requireConsoleInput(prompt);
        if (value.isBlank()) {
            throw new IllegalArgumentException("a value is required");
        }
        return value;
    }

    private String requireConsoleInput(String prompt) {
        String value = readLine(prompt);
        if (value == null) {
            throw new IllegalArgumentException("input ended unexpectedly");
        }
        return value.trim();
    }

    private String readLine(String prompt) {
        output.print(prompt);
        output.flush();
        return scanner.hasNextLine() ? scanner.nextLine() : null;
    }

    private String formatGpa(OptionalDouble value) {
        return value.isPresent()
                ? String.format(Locale.ROOT, "%.3f", value.getAsDouble()) : "N/A";
    }

    private String formatDifference(OptionalDouble projectedGpa, double targetGpa) {
        if (projectedGpa.isEmpty()) {
            return "N/A";
        }
        double difference = projectedGpa.getAsDouble() - targetGpa;
        if (Math.abs(difference) < 0.000_5) {
            return "0.000";
        }
        return String.format(Locale.ROOT, "%+.3f", difference);
    }

    private String truncate(String value, int maximumLength) {
        if (value.length() <= maximumLength) {
            return value;
        }
        return value.substring(0, maximumLength - 3) + "...";
    }

    private void printWelcome() {
        output.println("Intelligent Academic Performance Analysis and Retake Planning System");
        output.println("Java 17 Command-Line Version");
        output.println();
    }

    private void printMenu() {
        output.println("Main Menu");
        output.println("1.  Add an academic record manually");
        output.println("2.  Re-import academic records from CSV (replace current records)");
        output.println("3.  Re-import study programme from XLSX (replace current programme)");
        output.println("4.  Import study programme from PDF (not available in this release)");
        output.println("5.  View Overall GPA");
        output.println("6.  View Major/Relevant GPA");
        output.println("7.  Overall What-if Analysis");
        output.println("8.  Major/Relevant What-if Analysis");
        output.println("9.  Overall Retake Planning");
        output.println("10. Major/Relevant Retake Planning");
        output.println("11. Save original academic records");
        output.println("12. Export the latest analysis report");
        output.println("13. Configure pass grade, expected retake grade and maximum retake courses");
        output.println("0.  Exit");
    }
}
