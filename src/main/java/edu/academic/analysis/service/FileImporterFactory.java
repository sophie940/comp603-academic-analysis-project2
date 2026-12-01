package edu.academic.analysis.service;

import edu.academic.analysis.AcademicRecord;
import edu.academic.analysis.AcademicRecordCsvImporter;
import edu.academic.analysis.FileImporter;
import edu.academic.analysis.ProgrammePdfImporter;
import edu.academic.analysis.ProgrammeXlsxImporter;
import edu.academic.analysis.StudyProgramme;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Simple Factory that selects the matching {@link FileImporter} implementation
 * based on the selected file's extension.
 */
public final class FileImporterFactory {

    public FileImporter<List<AcademicRecord>> createRecordImporter(Path path) {
        String extension = extractExtension(path);
        if ("csv".equals(extension)) {
            return new AcademicRecordCsvImporter();
        }
        throw new IllegalArgumentException(
                "Unsupported academic record format: ." + extension + " (expected .csv)");
    }

    public FileImporter<StudyProgramme> createProgrammeImporter(Path path) {
        String extension = extractExtension(path);
        if ("xlsx".equals(extension)) {
            return new ProgrammeXlsxImporter();
        }
        if ("pdf".equals(extension)) {
            return new ProgrammePdfImporter();
        }
        throw new IllegalArgumentException(
                "Unsupported study programme format: ." + extension + " (expected .xlsx)");
    }

    private String extractExtension(Path path) {
        Objects.requireNonNull(path, "path must not be null");
        Path fileName = path.getFileName();
        if (fileName == null) {
            throw new IllegalArgumentException("Please select a valid file path");
        }
        String name = fileName.toString();
        int dotIndex = name.lastIndexOf('.');
        if (dotIndex <= 0 || dotIndex == name.length() - 1) {
            throw new IllegalArgumentException("File has no extension: " + name);
        }
        return name.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }
}
