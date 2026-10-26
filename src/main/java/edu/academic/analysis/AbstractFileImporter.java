package edu.academic.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

/**
 * Template base class that applies the same file validation before delegating
 * format-specific parsing to a concrete importer.
 */
public abstract class AbstractFileImporter<T> implements FileImporter<T> {

    @Override
    public final T importFile(Path path) throws IOException {
        validateReadableFile(path);
        return readFile(path);
    }

    protected abstract T readFile(Path path) throws IOException;

    protected final void requireExtension(Path path, String expectedExtension) {
        String fileName = path.getFileName().toString().toLowerCase(Locale.ROOT);
        String suffix = "." + expectedExtension.toLowerCase(Locale.ROOT);
        if (!fileName.endsWith(suffix)) {
            throw new IllegalArgumentException("Expected a " + suffix + " file: " + path);
        }
    }

    private void validateReadableFile(Path path) throws IOException {
        Objects.requireNonNull(path, "path must not be null");
        if (!Files.exists(path)) {
            throw new IOException("File does not exist: " + path);
        }
        if (!Files.isRegularFile(path)) {
            throw new IOException("Path is not a regular file: " + path);
        }
        if (!Files.isReadable(path)) {
            throw new IOException("File is not readable: " + path);
        }
    }
}
