package edu.academic.analysis;

import java.util.Objects;
import java.util.OptionalDouble;

/**
 * GPA values for the available scopes. An unavailable scope is represented by
 * OptionalDouble.empty(), never by an invented zero.
 */
public final class GpaSummary {
    private final OptionalDouble overallGpa;
    private final OptionalDouble majorGpa;

    public GpaSummary(OptionalDouble overallGpa, OptionalDouble majorGpa) {
        this.overallGpa = Objects.requireNonNull(overallGpa, "overallGpa must not be null");
        this.majorGpa = Objects.requireNonNull(majorGpa, "majorGpa must not be null");
    }

    public OptionalDouble getOverallGpa() {
        return overallGpa;
    }

    public OptionalDouble getMajorGpa() {
        return majorGpa;
    }

    @Override
    public String toString() {
        return "GpaSummary{overallGpa=" + format(overallGpa)
                + ", majorGpa=" + format(majorGpa) + '}';
    }

    private static String format(OptionalDouble value) {
        return value.isPresent() ? Double.toString(value.getAsDouble()) : "unavailable";
    }
}
