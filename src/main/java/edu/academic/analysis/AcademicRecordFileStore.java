package edu.academic.analysis;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Locale;
import java.util.Objects;

/**
 * Saves every original academic attempt in the same CSV format accepted by
 * AcademicRecordCsvImporter.
 */
public final class AcademicRecordFileStore {

    public void save(Path path, Collection<AcademicRecord> originalRecords)
            throws IOException {
        validateArguments(path, originalRecords);
        createParentDirectories(path);

        try (BufferedWriter writer = Files.newBufferedWriter(
                path, StandardCharsets.UTF_8)) {
            writer.write("courseCode,courseName,credits,grade");
            writer.newLine();
            for (AcademicRecord record : originalRecords) {
                writer.write(toCsv(record.getCourseCode()));
                writer.write(',');
                writer.write(toCsv(record.getCourseName()));
                writer.write(',');
                writer.write(Double.toString(record.getCredits()));
                writer.write(',');
                writer.write(Double.toString(record.getGrade()));
                writer.newLine();
            }
        }
    }

    private void validateArguments(
            Path path, Collection<AcademicRecord> originalRecords) {
        if (path == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        String fileName = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!fileName.endsWith(".csv")) {
            throw new IllegalArgumentException("Academic records must be saved as a .csv file");
        }
        Objects.requireNonNull(originalRecords, "originalRecords must not be null");
        if (originalRecords.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("originalRecords must not contain null elements");
        }
    }

    private void createParentDirectories(Path path) throws IOException {
        Path absoluteParent = path.toAbsolutePath().getParent();
        if (absoluteParent != null) {
            Files.createDirectories(absoluteParent);
        }
    }

    private String toCsv(String value) {
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }
}
