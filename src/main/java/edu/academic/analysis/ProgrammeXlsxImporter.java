package edu.academic.analysis;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Imports a StudyProgramme from the first worksheet of a predefined XLSX file.
 */
public final class ProgrammeXlsxImporter extends AbstractFileImporter<StudyProgramme> {

    private static final List<String> REQUIRED_HEADERS =
            List.of("coursecode", "coursename", "credits", "category", "relevant");

    @Override
    protected StudyProgramme readFile(Path path) throws IOException {
        requireExtension(path, "xlsx");

        try (InputStream input = Files.newInputStream(path);
                Workbook workbook = new XSSFWorkbook(input)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new IllegalArgumentException("XLSX file must contain a worksheet");
            }

            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) {
                throw new IllegalArgumentException("XLSX worksheet must contain a header row");
            }

            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            Map<String, Integer> columns = readHeader(headerRow, formatter, evaluator);
            List<ProgrammeCourse> courses = new ArrayList<>();
            Map<String, ProgrammeCourse> firstCourseByCode = new HashMap<>();

            for (int rowIndex = headerRow.getRowNum() + 1;
                    rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isBlank(row, formatter, evaluator)) {
                    continue;
                }

                ProgrammeCourse course = createCourse(
                        row, columns, formatter, evaluator, rowIndex + 1);
                validateDuplicateIdentity(course, firstCourseByCode, rowIndex + 1);
                courses.add(course);
            }
            return new StudyProgramme(courses);
        }
    }

    private Map<String, Integer> readHeader(
            Row row, DataFormatter formatter, FormulaEvaluator evaluator) {
        Map<String, Integer> columns = new LinkedHashMap<>();
        for (Cell cell : row) {
            String displayed = formatter.formatCellValue(cell, evaluator);
            String name = removeBom(displayed).trim().toLowerCase(Locale.ROOT);
            if (!name.isEmpty() && columns.putIfAbsent(name, cell.getColumnIndex()) != null) {
                throw new IllegalArgumentException("Duplicate XLSX header: " + displayed);
            }
        }
        for (String required : REQUIRED_HEADERS) {
            if (!columns.containsKey(required)) {
                throw new IllegalArgumentException("Missing required XLSX header: " + required);
            }
        }
        return columns;
    }

    private ProgrammeCourse createCourse(
            Row row,
            Map<String, Integer> columns,
            DataFormatter formatter,
            FormulaEvaluator evaluator,
            int displayRowNumber) {
        try {
            String code = readText(row, columns.get("coursecode"), formatter, evaluator);
            String name = readText(row, columns.get("coursename"), formatter, evaluator);
            double credits = readNumber(
                    row, columns.get("credits"), formatter, evaluator, "credits");
            String category = readText(row, columns.get("category"), formatter, evaluator);
            boolean relevant = readRelevant(
                    row, columns, formatter, evaluator, displayRowNumber);
            return new ProgrammeCourse(code, name, credits, category, relevant);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid programme course at XLSX row " + displayRowNumber + ": "
                            + exception.getMessage(), exception);
        }
    }

    private boolean readRelevant(
            Row row,
            Map<String, Integer> columns,
            DataFormatter formatter,
            FormulaEvaluator evaluator,
            int displayRowNumber) {
        String value = readText(row, columns.get("relevant"), formatter, evaluator)
                .toLowerCase(Locale.ROOT);
        return switch (value) {
            case "true", "yes", "1" -> true;
            case "false", "no", "0" -> false;
            default -> throw new IllegalArgumentException(
                    "relevant must be true/false, yes/no or 1/0 at XLSX row "
                            + displayRowNumber);
        };
    }

    private String readText(
            Row row, int column, DataFormatter formatter, FormulaEvaluator evaluator) {
        Cell cell = row.getCell(column, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        return cell == null ? "" : formatter.formatCellValue(cell, evaluator).trim();
    }

    private double readNumber(
            Row row,
            int column,
            DataFormatter formatter,
            FormulaEvaluator evaluator,
            String fieldName) {
        Cell cell = row.getCell(column, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return cell.getNumericCellValue();
        }
        String value = formatter.formatCellValue(cell, evaluator).trim();
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(fieldName + " must be numeric", exception);
        }
    }

    private boolean isBlank(Row row, DataFormatter formatter, FormulaEvaluator evaluator) {
        for (Cell cell : row) {
            if (!formatter.formatCellValue(cell, evaluator).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private void validateDuplicateIdentity(
            ProgrammeCourse course,
            Map<String, ProgrammeCourse> firstCourseByCode,
            int displayRowNumber) {
        ProgrammeCourse first = firstCourseByCode.putIfAbsent(course.getCourseCode(), course);
        if (first == null) {
            return;
        }
        if (!first.getCourseName().equals(course.getCourseName())
                || Double.compare(first.getCredits(), course.getCredits()) != 0
                || !first.getCategory().equals(course.getCategory())
                || first.isRelevant() != course.isRelevant()) {
            throw new IllegalArgumentException(
                    "Inconsistent programme data for duplicate course code "
                            + course.getCourseCode() + " at XLSX row " + displayRowNumber);
        }
    }

    private String removeBom(String value) {
        return value.startsWith("\uFEFF") ? value.substring(1) : value;
    }
}
