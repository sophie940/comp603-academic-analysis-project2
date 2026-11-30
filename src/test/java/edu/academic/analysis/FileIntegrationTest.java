package edu.academic.analysis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FileIntegrationTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void importsProvidedCsvSample() throws IOException {
        List<AcademicRecord> records = new AcademicRecordCsvImporter()
                .importFile(Path.of("samples", "academic-records.csv"));

        assertEquals(5, records.size());
        assertEquals(4, records.stream().map(AcademicRecord::getCourseCode).distinct().count());
    }

    @Test
    public void importsProvidedXlsxProgrammeSample() throws IOException {
        StudyProgramme programme = new ProgrammeXlsxImporter()
                .importFile(Path.of("samples", "study-programme.xlsx"));

        assertEquals(5, programme.getCourses().size());
        assertTrue(programme.isRelevant(
                new AcademicRecord("CS101", "Programming Fundamentals", 3.0, 70.0)));
        assertTrue(!programme.isRelevant(
                new AcademicRecord("GE101", "Academic Communication", 2.0, 70.0)));
    }

    @Test
    public void savedOriginalAttemptsCanBeImportedAgain() throws IOException {
        Path temporaryDirectory = temporaryFolder.getRoot().toPath();
        List<AcademicRecord> originals = List.of(
                new AcademicRecord("CS101", "Programming, Fundamentals", 3.0, 55.0),
                new AcademicRecord("CS101", "Programming, Fundamentals", 3.0, 78.0));
        Path output = temporaryDirectory.resolve("records.csv");

        new AcademicRecordFileStore().save(output, originals);
        List<AcademicRecord> imported = new AcademicRecordCsvImporter().importFile(output);

        assertEquals(2, imported.size());
        assertEquals(55.0, imported.get(0).getGrade(), 0.000_001);
        assertEquals(78.0, imported.get(1).getGrade(), 0.000_001);
        assertTrue(Files.size(output) > 0);
    }

    @Test
    public void xlsxImporterKeepsRelevanceAtCourseLevel() throws IOException {
        Path temporaryDirectory = temporaryFolder.getRoot().toPath();
        Path workbookPath = temporaryDirectory.resolve("programme.xlsx");
        try (Workbook workbook = new XSSFWorkbook();
                OutputStream output = Files.newOutputStream(workbookPath)) {
            Sheet sheet = workbook.createSheet("Programme");
            Row header = sheet.createRow(0);
            String[] headers = {"courseCode", "courseName", "credits", "category", "relevant"};
            for (int index = 0; index < headers.length; index++) {
                header.createCell(index).setCellValue(headers[index]);
            }
            addProgrammeRow(sheet.createRow(1), "CS101", "Programming", 3, "Shared", true);
            addProgrammeRow(sheet.createRow(2), "GE101", "Writing", 3, "Shared", false);
            workbook.write(output);
        }

        StudyProgramme programme = new ProgrammeXlsxImporter().importFile(workbookPath);

        assertTrue(programme.isRelevant(
                new AcademicRecord("CS101", "Programming", 3, 80)));
        assertTrue(!programme.isRelevant(
                new AcademicRecord("GE101", "Writing", 3, 80)));
    }

    private void addProgrammeRow(
            Row row, String code, String name, double credits, String category, boolean relevant) {
        row.createCell(0).setCellValue(code);
        row.createCell(1).setCellValue(name);
        row.createCell(2).setCellValue(credits);
        row.createCell(3).setCellValue(category);
        row.createCell(4).setCellValue(relevant);
    }
}
