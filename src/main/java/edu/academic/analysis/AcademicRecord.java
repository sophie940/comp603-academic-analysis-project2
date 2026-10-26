package edu.academic.analysis;

import java.util.Locale;
import java.util.Objects;

/**
 * One academic course attempt. Instances are immutable so simulations cannot
 * accidentally alter the imported or manually entered record.
 */
public final class AcademicRecord {
    private final String courseCode;
    private final String courseName;
    private final double credits;
    private final double grade;

    public AcademicRecord(String courseCode, String courseName, double credits, double grade) {
        this.courseCode = normalizeCourseCode(courseCode);
        this.courseName = requireText(courseName, "courseName");
        this.credits = requirePositiveFinite(credits, "credits");
        this.grade = requireGrade(grade);
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getCourseName() {
        return courseName;
    }

    public double getCredits() {
        return credits;
    }

    public double getGrade() {
        return grade;
    }

    /**
     * Creates a new attempt value for a simulation. The current record remains
     * unchanged.
     */
    public AcademicRecord withGrade(double newGrade) {
        return new AcademicRecord(courseCode, courseName, credits, newGrade);
    }

    static String normalizeCourseCode(String value) {
        return requireText(value, "courseCode").toUpperCase(Locale.ROOT);
    }

    static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return trimmed;
    }

    static double requirePositiveFinite(double value, String fieldName) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(fieldName + " must be a finite number greater than zero");
        }
        return value;
    }

    static double requireGrade(double value) {
        if (!Double.isFinite(value) || value < 0.0 || value > 100.0) {
            throw new IllegalArgumentException("grade must be a finite number between 0 and 100");
        }
        return value;
    }

    @Override
    public String toString() {
        return courseCode + " - " + courseName + " (" + credits + " credits, grade " + grade + ")";
    }
}
