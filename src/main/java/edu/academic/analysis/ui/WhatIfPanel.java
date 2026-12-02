package edu.academic.analysis.ui;

import edu.academic.analysis.AcademicRecord;
import edu.academic.analysis.GpaScope;
import edu.academic.analysis.service.AcademicDataListener;
import edu.academic.analysis.service.DiagnosisPlanService;
import edu.academic.analysis.service.PlanningSettings;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import static edu.academic.analysis.ui.PanelControls.*;
import static edu.academic.analysis.ui.UiTheme.*;

public class WhatIfPanel extends JPanel implements AcademicDataListener {
    private final DiagnosisPlanService service;
    private final JComboBox<GpaScope> scope = scopeBox();
    private final JTextField grade = createTextField(6);
    private final JLabel baseline = new JLabel("—");
    private final JLabel projected = new JLabel("—");
    private final JLabel gain = new JLabel("—");
    private final JLabel status = caption("");
    private final JLabel count = caption("0 course(s) selected");
    private final List<AcademicRecord> displayedCourses = new ArrayList<>();
    private final DefaultTableModel scenarios = new DefaultTableModel(new String[]{"Select", "Course Code",
            "Course Name", "Credits", "Current Grade", "Expected Grade", "Single Projected", "Single Gain"}, 0) {
        @Override public Class<?> getColumnClass(int col) { return col == 0 ? Boolean.class : Object.class; }
        @Override public boolean isCellEditable(int row, int col) { return col == 0; }
    };
    private final JTable courses = new JTable(scenarios) {
        @Override public String getToolTipText(MouseEvent event) {
            int row = rowAtPoint(event.getPoint());
            int col = columnAtPoint(event.getPoint());
            return row < 0 || col < 0 ? null : Objects.toString(getValueAt(row, col), "");
        }
    };
    private boolean refreshing;
    private double passGrade;

    public WhatIfPanel() { this(new DiagnosisPlanService()); }

    public WhatIfPanel(DiagnosisPlanService service) {
        this.service = Objects.requireNonNull(service);
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));
        JPanel top = transparent(new BorderLayout(0, 12));
        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(wireAction(createSecondaryButton("Refresh"), status, this::analyze));
        actions.add(wireAction(createSecondaryButton("Clear Selection"), status, () -> selectFailed(false)));
        top.add(createPageHeader("What-If Diagnosis",
                "Select courses in the table to simulate multi-course retakes and preview projected GPA", actions),
                BorderLayout.NORTH);
        JPanel kpis = transparent(new GridLayout(1, 3, 12, 0));
        kpis.add(createKpiCard("Baseline GPA", baseline, "Current effective GPA"));
        kpis.add(createKpiCard("Projected GPA", projected, "After selected retakes"));
        kpis.add(createKpiCard("GPA Improvement", gain, "Simulated retake gain"));
        baseline.setForeground(ACCENT_BLUE);
        top.add(kpis);
        add(top, BorderLayout.NORTH);
        add(buildCard());
        scenarios.addTableModelListener(event -> {
            if (!refreshing) selectionChanged();
        });
        grade.setText(Double.toString(PlanningSettings.DEFAULTS.expectedGrade()));
        try {
            var settings = service.loadSettings();
            scope.setSelectedItem(settings.scope());
            grade.setText(Double.toString(settings.expectedGrade()));
            analyze();
        } catch (SQLException | IllegalArgumentException | IllegalStateException ex) {
            status.setText(errorMessage(ex));
        }
        scope.addActionListener(event -> refreshData());
    }

    private JPanel buildCard() {
        JPanel card = createContentCard(new BorderLayout(0, 10), 16);
        JPanel tools = transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        field(tools, "Scope", scope);
        field(tools, "Expected Retake Grade", grade);
        tools.add(wireAction(createSecondaryButton("Analyze Single-Course"), status, this::analyze));
        tools.add(wireAction(createSecondaryButton("Select Failed"), status, () -> selectFailed(true)));
        tools.add(wireAction(createPrimaryButton("Simulate Selected"), status, this::simulate));
        card.add(tools, BorderLayout.NORTH);
        styleTable(courses);
        widths(courses, 64, 105, 240, 72, 105, 110, 118, 102);
        var renderer = courses.getDefaultRenderer(Object.class);
        courses.getColumnModel().getColumn(4).setCellRenderer((table, value, selected, focus, row, col) -> {
            var cell = renderer.getTableCellRendererComponent(table, value, selected, focus, row, col);
            if (value instanceof Number num && num.doubleValue() < passGrade) {
                cell.setForeground(DANGER_FG);
                cell.setFont(FONT_BODY_BOLD);
            }
            return cell;
        });
        card.add(wrapTable(courses));
        JPanel footer = transparent(new BorderLayout());
        footer.add(status, BorderLayout.WEST);
        footer.add(count, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    @Override
    public void onAcademicDataChanged() {
        if (SwingUtilities.isEventDispatchThread()) refreshData();
        else SwingUtilities.invokeLater(this::refreshData);
    }

    public void refreshData() {
        try {
            analyze();
        } catch (SQLException | IllegalArgumentException | IllegalStateException ex) {
            status.setText(errorMessage(ex));
        }
    }

    private void analyze() throws SQLException {
        refreshing = true;
        try {
            if (courses.isEditing()) courses.getCellEditor().cancelCellEditing();
            scenarios.setRowCount(0);
            displayedCourses.clear();
            baseline.setText("—");
            var selected = (GpaScope) scope.getSelectedItem();
            baseline.setText(display(service.currentGpa(selected)));
            passGrade = service.loadSettings().passGrade();
            double expected = number(grade, "Expected retake grade", 100);
            for (var scenario : service.analyseEach(selected, expected)) {
                var course = scenario.getSelectedCourses().get(0);
                displayedCourses.add(course);
                scenarios.addRow(new Object[]{false, course.getCourseCode(), course.getCourseName(),
                        course.getCredits(), course.getGrade(), expected, display(scenario.getProjectedGpa()),
                        displaySigned(scenario.getImprovement())});
            }
            status.setText(displayedCourses.isEmpty() ? "No effective courses in this scope."
                    : displayedCourses.size() + " effective courses.");
        } finally {
            refreshing = false;
            selectionChanged();
        }
    }

    private List<AcademicRecord> chosenCourses() {
        List<AcademicRecord> chosen = new ArrayList<>();
        for (int row = 0; row < displayedCourses.size(); row++) {
            if (Boolean.TRUE.equals(scenarios.getValueAt(row, 0))) chosen.add(displayedCourses.get(row));
        }
        return chosen;
    }

    private void selectionChanged() {
        count.setText(chosenCourses().size() + " course(s) selected");
        projected.setText("—");
        gain.setText("—");
        gain.setForeground(TEXT_PRIMARY);
    }

    private void selectFailed(boolean failedOnly) {
        refreshing = true;
        int failures = 0;
        try {
            for (int row = 0; row < displayedCourses.size(); row++) {
                boolean checked = failedOnly && displayedCourses.get(row).getGrade() < passGrade;
                if (checked) failures++;
                scenarios.setValueAt(checked, row, 0);
            }
        } finally {
            refreshing = false;
            selectionChanged();
        }
        status.setText(!failedOnly ? "Selection cleared." : failures == 0
                ? "No courses below the pass grade." : "Selected " + failures + " failed course(s).");
    }

    private void simulate() throws SQLException {
        var chosen = chosenCourses();
        if (chosen.isEmpty()) throw new IllegalArgumentException("Select at least one course in the table to simulate.");
        double expected = number(grade, "Expected retake grade", 100);
        var result = service.simulate((GpaScope) scope.getSelectedItem(), chosen, expected);
        projected.setText(display(result.getProjectedGpa()));
        gain.setText(displaySigned(result.getImprovement()));
        gain.setForeground(result.getImprovement().orElse(0) > 0 ? SUCCESS_FG : TEXT_PRIMARY);
        String codes = chosen.stream().map(AcademicRecord::getCourseCode).collect(Collectors.joining(", "));
        status.setText("Simulated " + codes + " at grade " + expected + ".");
    }
}
