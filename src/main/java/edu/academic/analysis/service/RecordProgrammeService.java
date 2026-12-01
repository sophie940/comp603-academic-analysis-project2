package edu.academic.analysis.service;

import edu.academic.analysis.AcademicRecord;
import edu.academic.analysis.AcademicRecordFileStore;
import edu.academic.analysis.GpaCalculator;
import edu.academic.analysis.GpaSummary;
import edu.academic.analysis.ProgrammeCourse;
import edu.academic.analysis.StudyProgramme;
import edu.academic.analysis.dao.AcademicRecordDao;
import edu.academic.analysis.dao.PersistedRecord;
import edu.academic.analysis.dao.ProgrammeDao;
import edu.academic.analysis.dao.SettingsDao;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Application service coordinating academic record management, study programme
 * imports, GPA summary calculation, and observer notifications.
 */
public final class RecordProgrammeService {
    public static final String KEY_PASS_GRADE = "pass_grade";
    public static final String KEY_SAMPLE_SEEDED = "sample_seeded";
    public static final double DEFAULT_PASS_GRADE = 60.0;

    private static final Path DEFAULT_RECORDS_SAMPLE = Path.of("samples", "academic-records.csv");
    private static final Path DEFAULT_PROGRAMME_SAMPLE = Path.of("samples", "study-programme.xlsx");

    private final AcademicRecordDao recordDao;
    private final ProgrammeDao programmeDao;
    private final SettingsDao settingsDao;
    private final GpaCalculator calculator;
    private final FileImporterFactory importerFactory;
    private final AcademicRecordFileStore recordFileStore;
    private final CopyOnWriteArrayList<AcademicDataListener> listeners;

    public RecordProgrammeService(
            AcademicRecordDao recordDao,
            ProgrammeDao programmeDao,
            SettingsDao settingsDao) {
        this.recordDao = Objects.requireNonNull(recordDao, "recordDao must not be null");
        this.programmeDao = Objects.requireNonNull(programmeDao, "programmeDao must not be null");
        this.settingsDao = Objects.requireNonNull(settingsDao, "settingsDao must not be null");
        this.calculator = new GpaCalculator();
        this.importerFactory = new FileImporterFactory();
        this.recordFileStore = new AcademicRecordFileStore();
        this.listeners = new CopyOnWriteArrayList<>();
    }

    public void addListener(AcademicDataListener listener) {
        if (listener != null) {
            listeners.addIfAbsent(listener);
        }
    }

    public void removeListener(AcademicDataListener listener) {
        listeners.remove(listener);
    }

    /**
     * Seeds sample CSV and XLSX data only on the very first launch so subsequent
     * restarts faithfully preserve user edits or intentional clears.
     */
    public void initializeSampleDataIfFirstRun() throws SQLException, IOException {
        Optional<String> seeded = settingsDao.get(KEY_SAMPLE_SEEDED);
        if (seeded.isPresent()) {
            return;
        }
        if (recordDao.findAll().isEmpty()
                && programmeDao.findAll().isEmpty()
                && Files.isRegularFile(DEFAULT_RECORDS_SAMPLE)
                && Files.isRegularFile(DEFAULT_PROGRAMME_SAMPLE)) {
            loadSampleData();
        } else {
            settingsDao.save(KEY_SAMPLE_SEEDED, "true");
        }
    }

    public void loadSampleData() throws SQLException, IOException {
        if (!Files.isRegularFile(DEFAULT_RECORDS_SAMPLE)
                || !Files.isRegularFile(DEFAULT_PROGRAMME_SAMPLE)) {
            throw new IOException("Sample files not found under samples/");
        }
        List<AcademicRecord> sampleRecords = importerFactory
                .createRecordImporter(DEFAULT_RECORDS_SAMPLE)
                .importFile(DEFAULT_RECORDS_SAMPLE);
        StudyProgramme sampleProgramme = importerFactory
                .createProgrammeImporter(DEFAULT_PROGRAMME_SAMPLE)
                .importFile(DEFAULT_PROGRAMME_SAMPLE);

        recordDao.replaceAll(sampleRecords);
        programmeDao.replaceAll(sampleProgramme);
        settingsDao.save(KEY_SAMPLE_SEEDED, "true");
        notifyListeners();
    }

    public double getPassGrade() throws SQLException {
        Optional<String> raw = settingsDao.get(KEY_PASS_GRADE);
        if (raw.isEmpty()) {
            return DEFAULT_PASS_GRADE;
        }
        try {
            double parsed = Double.parseDouble(raw.get().trim());
            if (Double.isFinite(parsed) && parsed >= 0.0 && parsed <= 100.0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {
            // Fall back to default when stored value is malformed.
        }
        return DEFAULT_PASS_GRADE;
    }

    public List<PersistedRecord> listRecords(String keyword, boolean failedOnly) throws SQLException {
        String trimmed = keyword == null ? "" : keyword.trim();
        if (trimmed.isEmpty() && !failedOnly) {
            return recordDao.findAll();
        }
        return recordDao.findByFilter(trimmed, failedOnly, getPassGrade());
    }

    public int addRecord(String courseCode, String courseName, double credits, double grade)
            throws SQLException {
        AcademicRecord record = new AcademicRecord(courseCode, courseName, credits, grade);
        int id = recordDao.insert(record);
        notifyListeners();
        return id;
    }

    public boolean updateRecord(
            int recordId, String courseCode, String courseName, double credits, double grade)
            throws SQLException {
        AcademicRecord updated = new AcademicRecord(courseCode, courseName, credits, grade);
        boolean changed = recordDao.update(recordId, updated);
        if (changed) {
            notifyListeners();
        }
        return changed;
    }

    public boolean deleteRecord(int recordId) throws SQLException {
        boolean deleted = recordDao.deleteById(recordId);
        if (deleted) {
            notifyListeners();
        }
        return deleted;
    }

    public void clearRecords() throws SQLException {
        recordDao.deleteAll();
        notifyListeners();
    }

    public int importRecords(Path path) throws IOException, SQLException {
        List<AcademicRecord> imported = importerFactory
                .createRecordImporter(path)
                .importFile(path);
        recordDao.replaceAll(imported);
        notifyListeners();
        return imported.size();
    }

    public void exportRecords(Path path) throws IOException, SQLException {
        List<AcademicRecord> records = recordDao.findAll().stream()
                .map(PersistedRecord::getRecord)
                .toList();
        recordFileStore.save(path, records);
    }

    public List<ProgrammeCourse> listProgrammeCourses() throws SQLException {
        return programmeDao.findAll();
    }

    public StudyProgramme loadStudyProgramme() throws SQLException {
        return programmeDao.loadStudyProgramme();
    }

    public StudyProgramme importProgramme(Path path) throws IOException, SQLException {
        StudyProgramme programme = importerFactory
                .createProgrammeImporter(path)
                .importFile(path);
        programmeDao.replaceAll(programme);
        notifyListeners();
        return programme;
    }

    public boolean updateCourseRelevance(String courseCode, boolean relevant) throws SQLException {
        boolean updated = programmeDao.updateRelevance(courseCode, relevant);
        if (updated) {
            notifyListeners();
        }
        return updated;
    }

    public void clearProgramme() throws SQLException {
        programmeDao.deleteAll();
        notifyListeners();
    }

    public GpaSummary calculateGpaSummary() throws SQLException {
        List<AcademicRecord> records = recordDao.findAll().stream()
                .map(PersistedRecord::getRecord)
                .toList();
        StudyProgramme programme = programmeDao.loadStudyProgramme();
        if (programme == null) {
            return new GpaSummary(calculator.calculateOverall(records), OptionalDouble.empty());
        }
        return calculator.calculate(records, programme);
    }

    private void notifyListeners() {
        for (AcademicDataListener listener : listeners) {
            listener.onAcademicDataChanged();
        }
    }
}
