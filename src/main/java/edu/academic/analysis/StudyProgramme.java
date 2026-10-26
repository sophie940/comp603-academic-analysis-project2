package edu.academic.analysis;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Programme course definitions. Relevance belongs to each individual course;
 * a relevant course never makes every course in the same category relevant.
 */
public final class StudyProgramme {
    private final List<ProgrammeCourse> courses;
    private final Set<String> relevantCategories;

    public StudyProgramme(List<ProgrammeCourse> courses, Set<String> relevantCategories) {
        Objects.requireNonNull(courses, "courses must not be null");
        Objects.requireNonNull(relevantCategories, "relevantCategories must not be null");

        if (courses.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("courses must not contain null elements");
        }

        this.courses = List.copyOf(courses);
        this.relevantCategories = courses.stream()
                .filter(ProgrammeCourse::isRelevant)
                .map(ProgrammeCourse::getCategory)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    public StudyProgramme(List<ProgrammeCourse> courses) {
        this(courses, Set.of());
    }

    /**
     * Matches by the normalized course code, which is the programme's primary
     * course identity.
     */
    public Optional<ProgrammeCourse> findMatch(AcademicRecord record) {
        Objects.requireNonNull(record, "record must not be null");
        return courses.stream()
                .filter(course -> course.getCourseCode().equals(record.getCourseCode()))
                .findFirst();
    }

    public boolean isRelevant(AcademicRecord record) {
        return findMatch(record)
                .map(ProgrammeCourse::isRelevant)
                .orElse(false);
    }

    public List<ProgrammeCourse> getCourses() {
        return courses;
    }

    public Set<String> getRelevantCategories() {
        return relevantCategories;
    }

}
