package edu.academic.analysis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

public class RetakePlannerTest {

    @Test
    public void everyQualifyingPlanContainsAllFailedCourses() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 2, 60.0);
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 50.0),
                new AcademicRecord("MA101", "Calculus", 3.0, 65.0));

        RecommendationResult result = planner.recommendOverall(records, 3.0, 85.0);

        assertEquals(RecommendationStatus.TARGET_REACHED, result.getStatus());
        assertTrue(result.getPlans().stream().allMatch(plan -> plan.getSelectedCourses().stream()
                .anyMatch(course -> course.getCourseCode().equals("CS101"))));
    }

    @Test
    public void failedCourseCountAboveMaximumIsConstraintConflict() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 1, 60.0);
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 50.0),
                new AcademicRecord("MA101", "Calculus", 3.0, 55.0));

        assertThrows(IllegalArgumentException.class,
                () -> planner.recommendOverall(records, 2.0, 85.0));
    }

    @Test
    public void returnsTargetReachedWhenAQualifyingPlanExists() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 1, 60.0);
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 50.0));

        RecommendationResult result = planner.recommendOverall(records, 4.0, 90.0);

        assertEquals(RecommendationStatus.TARGET_REACHED, result.getStatus());
        assertEquals(1, result.getPlans().size());
        assertEquals(4.0, result.getPlans().get(0).getProjectedGpa().orElseThrow(), 0.000_001);
    }

    @Test
    public void returnsNotReachedWhenNoPlanQualifiesWithinLimit() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 1, 60.0);
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 60.0));

        RecommendationResult result = planner.recommendOverall(records, 4.0, 64.0);

        assertEquals(RecommendationStatus.NOT_REACHED_WITHIN_LIMIT, result.getStatus());
        assertEquals(1, result.getPlans().size());
        assertEquals(1.4, result.getClosestProjectedGpa().orElseThrow(), 0.000_001);
        assertEquals(2.6, result.getGapToTarget().orElseThrow(), 0.000_001);
    }

    @Test
    public void alreadyMetRequiresNoFailedCourses() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 2, 60.0);
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 90.0));

        RecommendationResult result = planner.recommendOverall(records, 3.5, 85.0);

        assertEquals(RecommendationStatus.ALREADY_MET, result.getStatus());
        assertTrue(result.getPlans().isEmpty());
    }

    @Test
    public void acceptsMaximumTargetGpaOfFive() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 1, 60.0);
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3.0, 50.0));

        RecommendationResult result = planner.recommendOverall(records, 5.0, 100.0);

        assertEquals(RecommendationStatus.TARGET_REACHED, result.getStatus());
        assertEquals(5.0, result.getPlans().get(0).getProjectedGpa().orElseThrow(), 0.000_001);
        assertThrows(IllegalArgumentException.class,
                () -> planner.recommendOverall(records, 5.01, 100.0));
    }

    @Test
    public void reachedPlansAreOrderedByCourseCount() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 2, 60.0);
        List<AcademicRecord> records = List.of(
                new AcademicRecord("A", "A", 1.0, 60.0),
                new AcademicRecord("B", "B", 1.0, 70.0),
                new AcademicRecord("C", "C", 1.0, 90.0));

        RecommendationResult result = planner.recommendOverall(records, 3.3, 100.0);

        assertEquals(1, result.getPlans().get(0).getCourseCount());
        assertTrue(result.getPlans().stream()
                .dropWhile(plan -> plan.getCourseCount() == 1)
                .allMatch(plan -> plan.getCourseCount() == 2));
    }

    @Test
    public void equalCourseCountIsOrderedByProjectedGpaDescending() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 1, 60.0);
        List<AcademicRecord> records = List.of(
                new AcademicRecord("A", "A", 1.0, 60.0),
                new AcademicRecord("B", "B", 1.0, 70.0),
                new AcademicRecord("C", "C", 1.0, 90.0));

        RecommendationResult result = planner.recommendOverall(records, 3.3, 100.0);

        assertEquals("A", result.getPlans().get(0).getSelectedCourses().get(0).getCourseCode());
        assertTrue(result.getPlans().get(0).getProjectedGpa().orElseThrow()
                >= result.getPlans().get(1).getProjectedGpa().orElseThrow());
    }

    @Test
    public void majorPlansStillContainFailedNonRelevantCourses() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 2, 60.0);
        StudyProgramme programme = new StudyProgramme(List.of(
                new ProgrammeCourse("CS101", "Programming", 3, "Major", true),
                new ProgrammeCourse("GE101", "Writing", 2, "General", false)));
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3, 70),
                new AcademicRecord("GE101", "Writing", 2, 50));

        RecommendationResult result = planner.recommend(
                records, programme, GpaScope.MAJOR, 5.0, 100.0);

        assertEquals(RecommendationStatus.TARGET_REACHED, result.getStatus());
        assertTrue(result.getPlans().stream().allMatch(plan -> plan.getSelectedCourses().stream()
                .anyMatch(course -> course.getCourseCode().equals("GE101"))));
    }

    @Test
    public void majorOptionalCandidatesMustBeCourseLevelRelevant() {
        RetakePlanner planner = new RetakePlanner(new WhatIfAnalyzer(), 2, 60.0);
        StudyProgramme programme = new StudyProgramme(List.of(
                new ProgrammeCourse("CS101", "Programming", 3, "Shared", true),
                new ProgrammeCourse("GE101", "Writing", 2, "Shared", false)));
        List<AcademicRecord> records = List.of(
                new AcademicRecord("CS101", "Programming", 3, 70),
                new AcademicRecord("GE101", "Writing", 2, 70));

        List<AcademicRecord> optional = planner.findOptionalCourses(
                records, programme, GpaScope.MAJOR, 85.0);

        assertEquals(List.of("CS101"), optional.stream()
                .map(AcademicRecord::getCourseCode)
                .toList());
    }
}
