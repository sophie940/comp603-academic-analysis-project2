package edu.academic.analysis.service;

import edu.academic.analysis.*;
import edu.academic.analysis.dao.*;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public final class DiagnosisPlanService {
    private final AcademicRecordDao recordDao;
    private final ProgrammeDao programmeDao;
    private final SettingsDao settings;
    private final PlanHistoryDao history;
    private final GpaCalculator calculator = new GpaCalculator();
    private final WhatIfAnalyzer analyzer = new WhatIfAnalyzer();

    public DiagnosisPlanService() {
        this(DBManager.getInstance());
    }

    public DiagnosisPlanService(ConnectionProvider database) {
        Objects.requireNonNull(database, "database");
        recordDao = new AcademicRecordDao(database);
        programmeDao = new ProgrammeDao(database);
        settings = new SettingsDao(database);
        history = new PlanHistoryDao(database);
    }

    public PlanningSettings loadSettings() throws SQLException {
        var defaults = PlanningSettings.DEFAULTS;
        return new PlanningSettings(
                Double.parseDouble(settings.get(PlanningSettings.KEY_PASS_GRADE).orElse(Double.toString(defaults.passGrade()))),
                Double.parseDouble(settings.get(PlanningSettings.KEY_EXPECTED_RETAKE_GRADE).orElse(Double.toString(defaults.expectedGrade()))),
                Integer.parseInt(settings.get(PlanningSettings.KEY_MAX_RETAKE_COURSES).orElse(Integer.toString(defaults.maxCourses()))),
                GpaScope.valueOf(settings.get(PlanningSettings.KEY_GPA_SCOPE).orElse(defaults.scope().name())));
    }

    public void saveSettings(PlanningSettings values) throws SQLException {
        Objects.requireNonNull(values, "values");
        settings.save(PlanningSettings.KEY_PASS_GRADE, Double.toString(values.passGrade()));
        settings.save(PlanningSettings.KEY_EXPECTED_RETAKE_GRADE, Double.toString(values.expectedGrade()));
        settings.save(PlanningSettings.KEY_MAX_RETAKE_COURSES, Integer.toString(values.maxCourses()));
        settings.save(PlanningSettings.KEY_GPA_SCOPE, values.scope().name());
    }

    private record Inputs(List<AcademicRecord> records, StudyProgramme programme) {}

    private Inputs load(GpaScope scope) throws SQLException {
        Objects.requireNonNull(scope);
        var records = recordDao.findAll().stream()
                .map(PersistedRecord::getRecord).toList();
        var programme = scope == GpaScope.MAJOR
                ? programmeDao.loadStudyProgramme() : null;
        if (scope == GpaScope.MAJOR && programme == null) {
            throw new IllegalStateException("MAJOR analysis requires a stored study programme");
        }
        return new Inputs(records, programme);
    }

    private OptionalDouble baseline(Inputs data) {
        return data.programme() == null ? calculator.calculateOverall(data.records())
                : calculator.calculate(data.records(), data.programme()).getMajorGpa();
    }

    public OptionalDouble currentGpa(GpaScope scope) throws SQLException {
        return baseline(load(scope));
    }

    private Map<String, AcademicRecord> effectiveCourses(Inputs data) {
        var courses = new LinkedHashMap<String, AcademicRecord>();
        for (var record : data.records()) {
            if (data.programme() == null || data.programme().isRelevant(record)) {
                courses.merge(record.getCourseCode(), record,
                        (first, next) -> next.getGrade() > first.getGrade() ? next : first);
            }
        }
        return courses;
    }

    public List<AcademicRecord> listEffectiveCourses(GpaScope scope) throws SQLException {
        var data = load(scope);
        baseline(data); // Applies Project 1's duplicate-attempt consistency checks.
        return List.copyOf(effectiveCourses(data).values());
    }

    public List<RetakeScenario> analyseEach(GpaScope scope, double expectedGrade) throws SQLException {
        var data = load(scope);
        return analyzer.analyseEach(data.records(), data.programme(), scope, expectedGrade);
    }

    public RetakeScenario simulate(GpaScope scope, Collection<AcademicRecord> selected, double expectedGrade)
            throws SQLException {
        Objects.requireNonNull(selected, "selected");
        selected.forEach(course -> Objects.requireNonNull(course, "selected course"));
        var data = load(scope);
        var baseline = baseline(data);
        var available = effectiveCourses(data);
        var courses = selected.stream().map(course -> {
            var current = available.get(course.getCourseCode());
            if (current == null) throw new IllegalArgumentException("Course outside current scope: " + course.getCourseCode());
            return current;
        }).toList();
        var projected = scope == GpaScope.OVERALL
                ? analyzer.simulateOverall(data.records(), courses, expectedGrade)
                : analyzer.simulate(data.records(), data.programme(), courses, expectedGrade).getMajorGpa();
        var improvement = baseline.isPresent() && projected.isPresent()
                ? OptionalDouble.of(projected.getAsDouble() - baseline.getAsDouble()) : OptionalDouble.empty();
        return new RetakeScenario(courses, scope, expectedGrade, baseline, projected, improvement);
    }

    public GeneratedPlanBundle generatePlan(double targetGpa, PlanningSettings rules) throws SQLException {
        Objects.requireNonNull(rules, "rules");
        var data = load(rules.scope());
        var planner = new RetakePlanner(analyzer, rules.maxCourses(), rules.passGrade());
        var recommendation = planner.recommend(data.records(), data.programme(), rules.scope(),
                targetGpa, rules.expectedGrade());
        var singles = analyzer.analyseEach(data.records(), data.programme(), rules.scope(), rules.expectedGrade());
        return new GeneratedPlanBundle(new AnalysisReport(baseline(data), singles, Optional.of(recommendation)));
    }

    /** History has one selection per row. Store the planner's first returned plan. */
    public int savePlanSnapshot(GeneratedPlanBundle bundle) throws SQLException {
        Objects.requireNonNull(bundle, "bundle");
        var result = bundle.recommendation();
        var plans = result.getPlans();
        var projected = bundle.baselineGpa();
        String summary = "(none)";
        if (!plans.isEmpty()) {
            var plan = plans.get(0);
            projected = plan.getProjectedGpa();
            if (!plan.getSelectedCourses().isEmpty()) {
                summary = plan.getSelectedCourses().stream()
                        .map(course -> String.format(Locale.ROOT, "%s(%.2f->%.2f)", course.getCourseCode(),
                                course.getGrade(), Math.max(course.getGrade(), result.getExpectedGrade())))
                        .collect(Collectors.joining(", "));
            }
        }
        return history.save(new PlanHistoryDao.Snapshot(result.getScope().name(), nullable(bundle.baselineGpa()),
                result.getTargetGpa(), nullable(projected), result.getStatus().name(), summary));
    }

    private static Double nullable(OptionalDouble value) {
        return value.isPresent() ? value.getAsDouble() : null;
    }

    public List<PlanHistoryDao.SavedPlan> listSavedPlans() throws SQLException {
        return history.findAll();
    }

    public boolean deleteSavedPlan(int id) throws SQLException {
        return history.delete(id);
    }

    public void exportAnalysisReport(Path path, GeneratedPlanBundle bundle) throws IOException {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(bundle, "bundle");
        new AnalysisReportExporter().export(path, bundle.report());
    }
}
