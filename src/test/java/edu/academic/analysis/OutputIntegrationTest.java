package edu.academic.analysis;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class OutputIntegrationTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void blankCsvPathUsesSampleAndOverallWorksWithoutProgramme() {
        String output = runCui("2\n\n3\n5\n0\n");

        assertTrue(output.contains("CSV path [default: samples/academic-records.csv]: "));
        assertTrue(output.contains("Imported 5 original academic record(s)"));
        assertTrue(output.contains("Study programme skipped"));
        assertTrue(output.contains("Overall GPA: 2.900"));
    }

    @Test
    public void nonBlankMissingCsvPathIsRejectedBeforeRetryingWithSample() {
        Path missing = temporaryFolder.getRoot().toPath().resolve("missing.csv");

        String output = runCui("2\n" + missing + "\n\n3\n0\n");

        assertTrue(output.contains("CSV import failed"));
        assertTrue(output.contains(missing.toString()));
        assertTrue(output.indexOf("CSV import failed") < output.indexOf("Imported 5 original academic record(s)"));
    }

    @Test
    public void blankXlsxPathUsesSample() {
        String output = runCui("2\n\n1\n\n6\n0\n");

        assertTrue(output.contains("XLSX path [default: samples/study-programme.xlsx]: "));
        assertTrue(output.contains("5 course(s), including 4 Major/Relevant course(s)"));
        assertTrue(output.contains("Major/Relevant-course GPA: 2.660"));
    }

    @Test
    public void pdfOptionClearlyStatesThatItIsNotEnabled() {
        String output = runCui("2\n\n2\n3\n0\n");

        assertTrue(output.contains("PDF import is not implemented in this release"));
        assertTrue(output.contains("Please use an XLSX file in the required format"));
    }

    @Test
    public void reimportingCsvReplacesCurrentRecords() throws IOException {
        Path replacement = temporaryFolder.getRoot().toPath().resolve("replacement.csv");
        Files.writeString(replacement,
                "courseCode,courseName,credits,grade\nNEW101,Replacement Course,2,100\n",
                StandardCharsets.UTF_8);

        String output = runCui("2\n\n3\n2\n" + replacement + "\n5\n0\n");

        assertTrue(output.contains("Imported 1 original academic record(s)"));
        assertTrue(output.contains("Overall GPA: 5.000"));
    }

    @Test
    public void reimportingXlsxReplacesCurrentProgramme() throws IOException {
        Path replacement = temporaryFolder.getRoot().toPath().resolve("replacement.xlsx");
        createProgrammeWorkbook(replacement, "GE101", "Academic Communication", true);

        String output = runCui(
                "2\n\n1\n\n3\n" + replacement + "\n6\n0\n");

        assertTrue(output.contains("1 course(s), including 1 Major/Relevant course(s)"));
        assertTrue(output.contains("Major/Relevant-course GPA: 4.100"));
    }

    @Test
    public void majorFunctionWithoutProgrammeShowsClearMessage() {
        String output = runCui("2\n\n3\n6\n0\n");

        assertTrue(output.contains("This Major/Relevant function requires a StudyProgramme"));
        assertTrue(output.contains("Import an XLSX study programme first"));
    }

    @Test
    public void recommendationOutputShowsAllCodesNamesAndDifferentPlanSizes()
            throws IOException {
        Path records = temporaryFolder.getRoot().toPath().resolve("planning.csv");
        Files.writeString(records,
                "courseCode,courseName,credits,grade\n"
                        + "A101,Alpha Course,1,60\n"
                        + "B101,Beta Course,1,70\n",
                StandardCharsets.UTF_8);

        String output = runCui("2\n" + records + "\n3\n9\n3.0\n100\n0\n");

        assertTrue(output.contains("Plan 1"));
        assertTrue(output.contains("Plan 2"));
        assertTrue(output.contains("Plan 3"));
        assertTrue(output.contains("Courses: A101, B101"));
        assertTrue(output.contains("Course names: Alpha Course, Beta Course"));
        assertTrue(output.contains("Course count: 1"));
        assertTrue(output.contains("Course count: 2"));
        assertTrue(output.contains("Target GPA: 3.000"));
        assertTrue(output.contains("Expected retake grade: 100.00"));
        assertTrue(output.contains("Projected GPA: 5.000"));
        assertTrue(output.contains("Gap: +2.000"));
        assertTrue(output.contains("Status: TARGET_REACHED"));
        assertTrue(!output.contains("Courses: A101, B101..."));
    }

    @Test
    public void outputPathValidationRejectsDirectoriesAndAcceptsFullFilePaths() {
        Path tempDirectory = temporaryFolder.getRoot().toPath();
        Path csv = tempDirectory.resolve("saved-records.csv");
        Path report = tempDirectory.resolve("analysis-report.txt");

        assertThrows(IllegalArgumentException.class,
                () -> AcademicAnalysisCUI.validateOutputFilePath(tempDirectory, ".csv"));
        assertThrows(IllegalArgumentException.class,
                () -> AcademicAnalysisCUI.validateOutputFilePath(
                        tempDirectory.resolve("saved-records"), ".csv"));
        assertThrows(IllegalArgumentException.class,
                () -> AcademicAnalysisCUI.validateOutputFilePath(csv, ".txt"));
        AcademicAnalysisCUI.validateOutputFilePath(csv, ".csv");
        AcademicAnalysisCUI.validateOutputFilePath(report, ".txt");
    }

    @Test
    public void savingToDirectoryPathIsRejectedByCui() {
        Path tempDirectory = temporaryFolder.getRoot().toPath();
        String output = runCui("2\n\n3\n11\n" + tempDirectory + "\n0\n");

        assertTrue(output.contains("a folder is not enough; enter the complete file path"));
        assertTrue(output.contains("Example: E:\\Downloads\\saved-records.csv"));
    }

    @Test
    public void cuiExportsReportToValidatedTxtPath() {
        Path report = temporaryFolder.getRoot().toPath().resolve("analysis-report.txt");

        String output = runCui("2\n\n3\n7\n\n12\n" + report + "\n0\n");

        assertTrue(Files.exists(report));
        assertTrue(output.contains("Analysis report exported to"));
    }

    @Test
    public void exporterIncludesClosestPlanAndGap() throws IOException {
        Path temporaryDirectory = temporaryFolder.getRoot().toPath();
        AcademicRecord course = new AcademicRecord("CS101", "Programming", 3, 60);
        RetakeScenario closest = new RetakeScenario(
                List.of(course),
                GpaScope.OVERALL,
                64,
                OptionalDouble.of(1.0),
                OptionalDouble.of(1.4),
                OptionalDouble.of(0.4));
        RecommendationResult result = new RecommendationResult(
                RecommendationStatus.NOT_REACHED_WITHIN_LIMIT,
                GpaScope.OVERALL,
                4.0,
                64,
                1,
                60,
                List.of(closest));
        AnalysisReport report = new AnalysisReport(
                OptionalDouble.of(1.0), List.of(closest), Optional.of(result));
        Path output = temporaryDirectory.resolve("report.txt");

        new AnalysisReportExporter().export(output, report);

        String text = Files.readString(output);
        assertTrue(text.contains("closest valid plan is shown"));
        assertTrue(text.contains("Closest Projected GPA: 1.400"));
        assertTrue(text.contains("Gap/Difference: 2.600"));
    }

    private String runCui(String inputText) {
        ByteArrayInputStream input = new ByteArrayInputStream(
                inputText.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);

        new AcademicAnalysisCUI(input, output).run();

        return bytes.toString(StandardCharsets.UTF_8);
    }

    private void createProgrammeWorkbook(
            Path path, String code, String name, boolean relevant) throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
                OutputStream output = Files.newOutputStream(path)) {
            Sheet sheet = workbook.createSheet("Programme");
            Row header = sheet.createRow(0);
            String[] headers = {"courseCode", "courseName", "credits", "category", "relevant"};
            for (int index = 0; index < headers.length; index++) {
                header.createCell(index).setCellValue(headers[index]);
            }
            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue(code);
            row.createCell(1).setCellValue(name);
            row.createCell(2).setCellValue(2);
            row.createCell(3).setCellValue("General");
            row.createCell(4).setCellValue(relevant);
            workbook.write(output);
        }
    }
}
