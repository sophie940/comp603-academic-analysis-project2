package edu.academic.analysis;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Imports academic attempts from UTF-8 CSV.
 */
public final class AcademicRecordCsvImporter
        extends AbstractFileImporter<List<AcademicRecord>> {

    private static final List<String> REQUIRED_HEADERS =
            List.of("coursecode", "coursename", "credits", "grade");

    @Override
    protected List<AcademicRecord> readFile(Path path) throws IOException {
        requireExtension(path, "csv");

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IllegalArgumentException("CSV file must contain a header row");
            }

            Map<String, Integer> columns = readHeader(headerLine);
            List<AcademicRecord> records = new ArrayList<>();
            Map<String, AcademicRecord> firstAttemptByCode = new HashMap<>();

            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }

                List<String> values = parseCsvLine(line, lineNumber);
                AcademicRecord record = createRecord(values, columns, lineNumber);
                validateDuplicateIdentity(record, firstAttemptByCode, lineNumber);
                records.add(record);
            }
            return List.copyOf(records);
        }
    }

    private Map<String, Integer> readHeader(String headerLine) {
        List<String> headers = parseCsvLine(removeBom(headerLine), 1);
        Map<String, Integer> columns = new LinkedHashMap<>();
        for (int index = 0; index < headers.size(); index++) {
            String name = normalizeHeader(headers.get(index));
            if (columns.putIfAbsent(name, index) != null) {
                throw new IllegalArgumentException("Duplicate CSV header: " + headers.get(index));
            }
        }
        for (String required : REQUIRED_HEADERS) {
            if (!columns.containsKey(required)) {
                throw new IllegalArgumentException("Missing required CSV header: " + required);
            }
        }
        return columns;
    }

    private AcademicRecord createRecord(
            List<String> values, Map<String, Integer> columns, int lineNumber) {
        try {
            String code = valueAt(values, columns.get("coursecode"), "courseCode", lineNumber);
            String name = valueAt(values, columns.get("coursename"), "courseName", lineNumber);
            double credits = parseNumber(
                    valueAt(values, columns.get("credits"), "credits", lineNumber),
                    "credits", lineNumber);
            double grade = parseNumber(
                    valueAt(values, columns.get("grade"), "grade", lineNumber),
                    "grade", lineNumber);
            return new AcademicRecord(code, name, credits, grade);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid academic record at CSV line " + lineNumber + ": "
                            + exception.getMessage(), exception);
        }
    }

    private void validateDuplicateIdentity(
            AcademicRecord record,
            Map<String, AcademicRecord> firstAttemptByCode,
            int lineNumber) {
        AcademicRecord first = firstAttemptByCode.putIfAbsent(record.getCourseCode(), record);
        if (first == null) {
            return;
        }
        if (!first.getCourseName().equals(record.getCourseName())
                || Double.compare(first.getCredits(), record.getCredits()) != 0) {
            throw new IllegalArgumentException(
                    "Inconsistent course name or credits for duplicate course code "
                            + record.getCourseCode() + " at CSV line " + lineNumber);
        }
    }

    private String valueAt(List<String> values, int index, String fieldName, int lineNumber) {
        if (index >= values.size()) {
            throw new IllegalArgumentException(
                    "missing " + fieldName + " value at CSV line " + lineNumber);
        }
        return values.get(index);
    }

    private double parseNumber(String value, String fieldName, int lineNumber) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    fieldName + " must be numeric at CSV line " + lineNumber, exception);
        }
    }

    private List<String> parseCsvLine(String line, int lineNumber) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;

        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (character == '"') {
                if (quoted && index + 1 < line.length() && line.charAt(index + 1) == '"') {
                    current.append('"');
                    index++;
                } else {
                    quoted = !quoted;
                }
            } else if (character == ',' && !quoted) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }

        if (quoted) {
            throw new IllegalArgumentException("Unclosed quoted value at CSV line " + lineNumber);
        }
        values.add(current.toString());
        return values;
    }

    private String normalizeHeader(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private String removeBom(String value) {
        return value.startsWith("\uFEFF") ? value.substring(1) : value;
    }
}
