package edu.academic.analysis;

/**
 * A course definition supplied by a study programme.
 */
public final class ProgrammeCourse {
    private final String courseCode;
    private final String courseName;
    private final double credits;
    private final String category;
    private final boolean relevant;

    public ProgrammeCourse(String courseCode, String courseName, double credits, String category) {
        this(courseCode, courseName, credits, category, isRelevantByDefault(category));
    }

    public ProgrammeCourse(
            String courseCode,
            String courseName,
            double credits,
            String category,
            boolean relevant) {
        this.courseCode = AcademicRecord.normalizeCourseCode(courseCode);
        this.courseName = AcademicRecord.requireText(courseName, "courseName");
        this.credits = AcademicRecord.requirePositiveFinite(credits, "credits");
        this.category = AcademicRecord.requireText(category, "category");
        this.relevant = relevant;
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

    public String getCategory() {
        return category;
    }

    public boolean isRelevant() {
        return relevant;
    }

    @Override
    public String toString() {
        return courseCode + " - " + courseName + " (" + category + ", " + credits
                + " credits, relevant=" + relevant + ")";
    }

    private static boolean isRelevantByDefault(String category) {
        String normalized = AcademicRecord.requireText(category, "category");
        return "学科必修".equals(normalized) || "学科限选".equals(normalized);
    }
}
