package edu.academic.analysis.service;

import edu.academic.analysis.GpaScope;
import edu.academic.analysis.RetakePlanner;
import edu.academic.analysis.WhatIfAnalyzer;

public record PlanningSettings(double passGrade, double expectedGrade, int maxCourses, GpaScope scope) {
    public static final String KEY_PASS_GRADE = "pass_grade";
    public static final String KEY_EXPECTED_RETAKE_GRADE = "expected_retake_grade";
    public static final String KEY_MAX_RETAKE_COURSES = "max_retake_courses";
    public static final String KEY_GPA_SCOPE = "gpa_scope";

    public static final PlanningSettings DEFAULTS = new PlanningSettings(RetakePlanner.DEFAULT_PASS_GRADE,
            WhatIfAnalyzer.DEFAULT_EXPECTED_GRADE, RetakePlanner.DEFAULT_MAX_COURSES, GpaScope.OVERALL);

    public PlanningSettings {
        validateGrade(passGrade, KEY_PASS_GRADE);
        validateGrade(expectedGrade, KEY_EXPECTED_RETAKE_GRADE);
        if (maxCourses < 1) throw new IllegalArgumentException("max_retake_courses must be positive");
        if (scope == null) throw new IllegalArgumentException("gpa_scope is required");
    }

    private static void validateGrade(double grade, String key) {
        if (!Double.isFinite(grade) || grade < 0 || grade > 100) {
            throw new IllegalArgumentException(key + " must be between 0 and 100");
        }
    }
}
