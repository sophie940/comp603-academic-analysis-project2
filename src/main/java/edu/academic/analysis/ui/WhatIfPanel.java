package edu.academic.analysis.ui;

import edu.academic.analysis.AcademicRecord;
import edu.academic.analysis.GpaScope;
import edu.academic.analysis.service.AcademicDataListener;
import edu.academic.analysis.service.DiagnosisPlanService;
import edu.academic.analysis.service.PlanningSettings;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import static edu.academic.analysis.ui.PanelControls.*;

public class WhatIfPanel extends JPanel implements AcademicDataListener {
    private final DiagnosisPlanService service;
    private final JComboBox<GpaScope> scope = new JComboBox<>(GpaScope.values());
    private final JTextField grade = new JTextField(5);
    private final JTextField codes = new JTextField(18);
    private final JLabel summary = new JLabel();
    private final JLabel status = new JLabel();
    private final DefaultTableModel scenarios = table("Course Code", "Course Name", "Credits",
            "Current Grade", "Expected Grade", "Baseline GPA", "Projected GPA", "Improvement");

    public WhatIfPanel() { this(new DiagnosisPlanService()); }

    public WhatIfPanel(DiagnosisPlanService service) {
        super(new BorderLayout());
        this.service = Objects.requireNonNull(service);
        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        JPanel analysis = new JPanel();
        field(analysis, "GPA Scope", scope);
        field(analysis, "Expected Retake Grade", grade);
        analysis.add(button("Refresh / Analyze Single-Course", status, this::analyze));
        controls.add(analysis);
        JPanel simulation = new JPanel();
        field(simulation, "Course codes (e.g. CS101, MA101)", codes);
        simulation.add(button("Simulate Selected Courses", status, this::simulate));
        controls.add(simulation);
        add(controls, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(scenarios)), BorderLayout.CENTER);
        JPanel footer = new JPanel(new java.awt.GridLayout(2, 1));
        footer.add(summary);
        footer.add(status);
        add(footer, BorderLayout.SOUTH);

        grade.setText(Double.toString(PlanningSettings.DEFAULTS.expectedGrade()));
        try {
            var settings = service.loadSettings();
            scope.setSelectedItem(settings.scope());
            grade.setText(Double.toString(settings.expectedGrade()));
            refreshData();
        } catch (SQLException | IllegalArgumentException ex) {
            status.setText(errorMessage(ex));
        }
        scope.addActionListener(event -> refreshData());
    }

    @Override
    public void onAcademicDataChanged() {
        if (SwingUtilities.isEventDispatchThread()) {
            refreshData();
        } else {
            SwingUtilities.invokeLater(this::refreshData);
        }
    }

    public void refreshData() {
        try {
            analyze();
        } catch (SQLException | IllegalArgumentException | IllegalStateException ex) {
            status.setText(errorMessage(ex));
        }
    }

    private void analyze() throws SQLException {
        scenarios.setRowCount(0);
        showSummary("—", "—", "—");
        GpaScope selected = (GpaScope) scope.getSelectedItem();
        double expected = number(grade, "Expected retake grade", 100);
        var courses = service.listEffectiveCourses(selected);
        var baseline = service.currentGpa(selected);
        for (var scenario : service.analyseEach(selected, expected)) {
            var course = scenario.getSelectedCourses().get(0);
            scenarios.addRow(new Object[]{course.getCourseCode(), course.getCourseName(), course.getCredits(),
                    course.getGrade(), scenario.getExpectedGrade(), display(scenario.getBaselineGpa()),
                    display(scenario.getProjectedGpa()), display(scenario.getImprovement())});
        }
        showSummary(display(baseline), "—", "—");
        status.setText(courses.isEmpty() ? "No effective courses in this scope." : courses.size() + " effective courses.");
    }

    private void simulate() throws SQLException {
        GpaScope selected = (GpaScope) scope.getSelectedItem();
        double expected = number(grade, "Expected retake grade", 100);
        Map<String, AcademicRecord> available = new HashMap<>();
        for (var course : service.listEffectiveCourses(selected)) available.put(course.getCourseCode(), course);
        var choices = new LinkedHashSet<AcademicRecord>();
        for (String token : codes.getText().split(",", -1)) {
            String code = token.trim();
            if (code.isEmpty()) throw new IllegalArgumentException("Enter a course code between each comma.");
            var course = available.get(code);
            if (course == null) throw new IllegalArgumentException("Unknown course in this scope: " + code);
            if (!choices.add(course)) throw new IllegalArgumentException("Course entered twice: " + code);
        }
        var result = service.simulate(selected, choices, expected);
        showSummary(display(result.getBaselineGpa()), display(result.getProjectedGpa()), display(result.getImprovement()));
        status.setText("Simulated " + codes.getText().trim() + " at grade " + expected + ".");
    }

    private void showSummary(String baseline, String projected, String improvement) {
        summary.setText("Baseline GPA: " + baseline + "     Projected GPA: " + projected + "     Improvement: " + improvement);
    }
}
