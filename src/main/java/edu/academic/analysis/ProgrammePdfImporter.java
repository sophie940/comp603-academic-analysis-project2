package edu.academic.analysis;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Optional PDF importer placeholder. PDF parsing can be enabled later by adding
 * Apache Tika without affecting the required CSV and XLSX workflows.
 */
public final class ProgrammePdfImporter extends AbstractFileImporter<StudyProgramme> {

    @Override
    protected StudyProgramme readFile(Path path) throws IOException {
        requireExtension(path, "pdf");
        throw new IOException(
                "PDF import is an optional future extension. Please convert the study "
                        + "programme to the predefined XLSX format before importing.");
    }
}
