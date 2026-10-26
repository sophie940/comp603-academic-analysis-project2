package edu.academic.analysis;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;

/**
 * Calculates weighted GPA values after reducing repeated attempts to the
 * highest-grade attempt for each course code.
 */
public final class GpaCalculator {
    public static final double MAX_GPA = 5.0;

    public OptionalDouble calculateOverall(Collection<AcademicRecord> records) {
        return calculateWeighted(effectiveRecords(records));
    }

    public GpaSummary calculate(
            Collection<AcademicRecord> records, StudyProgramme programme) {
        if (programme == null) {
            throw new IllegalArgumentException("StudyProgramme is required for Major GPA");
        }

        List<AcademicRecord> effective = effectiveRecords(records);
        OptionalDouble overall = calculateWeighted(effective);
        OptionalDouble major = calculateWeighted(
                effective.stream().filter(programme::isRelevant).toList());
        return new GpaSummary(overall, major);
    }

    public double toGradePoint(double grade) {
        AcademicRecord.requireGrade(grade);
        return grade < 60.0 ? 0.0 : grade * 0.1 - 5.0;
    }

    List<AcademicRecord> effectiveRecords(Collection<AcademicRecord> records) {
        Objects.requireNonNull(records, "records must not be null");
        Map<String, AcademicRecord> effectiveByCode = new LinkedHashMap<>();

        for (AcademicRecord record : records) {
            if (record == null) {
                throw new IllegalArgumentException("records must not contain null elements");
            }

            AcademicRecord existing = effectiveByCode.get(record.getCourseCode());
            if (existing == null) {
                effectiveByCode.put(record.getCourseCode(), record);
                continue;
            }

            validateConsistentAttempts(existing, record);
            if (record.getGrade() > existing.getGrade()) {
                effectiveByCode.put(record.getCourseCode(), record);
            }
        }
        return List.copyOf(effectiveByCode.values());
    }

    private OptionalDouble calculateWeighted(Collection<AcademicRecord> records) {
        double weightedPoints = 0.0;
        double totalCredits = 0.0;
        for (AcademicRecord record : records) {
            weightedPoints += toGradePoint(record.getGrade()) * record.getCredits();
            totalCredits += record.getCredits();
        }
        if (totalCredits == 0.0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(weightedPoints / totalCredits);
    }

    private void validateConsistentAttempts(AcademicRecord first, AcademicRecord other) {
        if (!first.getCourseName().equals(other.getCourseName())
                || Double.compare(first.getCredits(), other.getCredits()) != 0) {
            throw new IllegalArgumentException(
                    "Inconsistent course name or credits for duplicate course code "
                            + first.getCourseCode());
        }
    }
}
