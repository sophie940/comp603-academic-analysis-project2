package edu.academic.analysis;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Common contract for all supported file imports.
 *
 * @param <T> type produced by the importer
 */
public interface FileImporter<T> {
    T importFile(Path path) throws IOException;
}
