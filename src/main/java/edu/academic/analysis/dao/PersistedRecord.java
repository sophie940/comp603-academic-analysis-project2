package edu.academic.analysis.dao;

import edu.academic.analysis.AcademicRecord;
import java.util.Objects;

/**
 * Pairs a database-generated record ID with its immutable {@link AcademicRecord}
 * domain object so specific course attempts can be updated or deleted.
 */
public final class PersistedRecord {
    private final int recordId;
    private final AcademicRecord record;

    public PersistedRecord(int recordId, AcademicRecord record) {
        if (recordId <= 0) {
            throw new IllegalArgumentException("recordId must be positive");
        }
        this.recordId = recordId;
        this.record = Objects.requireNonNull(record, "record must not be null");
    }

    public int getRecordId() {
        return recordId;
    }

    public AcademicRecord getRecord() {
        return record;
    }
}
