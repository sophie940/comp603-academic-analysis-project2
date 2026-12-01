package edu.academic.analysis.ui;

import edu.academic.analysis.AcademicRecord;
import edu.academic.analysis.GpaCalculator;
import edu.academic.analysis.GpaScope;
import edu.academic.analysis.service.AcademicDataListener;
import edu.academic.analysis.service.DiagnosisPlanService;
import edu.academic.analysis.service.GeneratedPlanBundle;
import edu.academic.analysis.service.PlanningSettings;
import java.awt.BorderLayout;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import static edu.academic.analysis.ui.PanelControls.*;

public class RetakePlannerPanel extends JPanel implements AcademicDataListener {
    private final DiagnosisPlanService service;
    private GeneratedPlanBundle latestBundle;
    private final JComboBox<GpaScope> scope = new JComboBox<>(GpaScope.values());
    private final JTextField target = new JTextField(5);
    private final JTextField maximum = new JTextField(4);
    private final JTextField pass = new JTextField(5);
    private final JTextField expected = new JTextField(5);
    private final JLabel status = new JLabel();
    private final JLabel result = new JLabel("Generate a plan to see results.");
    private final DefaultTableModel plans = table("Selected Courses", "Baseline GPA", "Projected GPA", "Improvement");
    private final DefaultTableModel history = table("ID", "Created At", "Scope", "Baseline GPA", "Target GPA",
            "Projected GPA", "Status", "Selected Courses");
    private final JTable historyTable = new JTable(history);

    public RetakePlannerPanel() { this(new DiagnosisPlanService()); }

    public RetakePlannerPanel(DiagnosisPlanService service) {
        super(new BorderLayout());
        this.service = Objects.requireNonNull(service);
        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        JPanel criteria = new JPanel();
        field(criteria, "GPA Scope", scope);
        field(criteria, "Target GPA", target);
        field(criteria, "Max Retake Courses", maximum);
        controls.add(criteria);
        JPanel grades = new JPanel();
        field(grades, "Pass Grade", pass);
        field(grades, "Expected Retake Grade", expected);
        grades.add(button("Save Rules", status, () -> {
            service.saveSettings(readRules());
            status.setText("Rules saved.");
        }));
        grades.add(button("Generate Plan", status, this::generate));
        controls.add(grades);
        add(controls, BorderLayout.NORTH);

        JPanel generated = new JPanel(new BorderLayout());
        generated.add(result, BorderLayout.NORTH);
        generated.add(new JScrollPane(new JTable(plans)), BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.add(button("Save Snapshot", status, this::saveSnapshot));
        actions.add(button("Export TXT Report", status, this::export));
        generated.add(actions, BorderLayout.SOUTH);
        JPanel saved = new JPanel(new BorderLayout());
        saved.setBorder(BorderFactory.createTitledBorder("Saved plan history"));
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        saved.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        saved.add(button("Delete Selected Snapshot", status, this::deleteSnapshot), BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, generated, saved);
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        showRules(PlanningSettings.DEFAULTS);
        refreshData();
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
        String message = "";
        try {
            showRules(service.loadSettings());
        } catch (SQLException | IllegalArgumentException ex) {
            message = "Settings: " + errorMessage(ex);
        }
        try {
            reloadHistory();
            if (message.isEmpty() && history.getRowCount() == 0) message = "No saved snapshots.";
        } catch (SQLException ex) {
            message = (message + " History: " + errorMessage(ex)).trim();
        }
        status.setText(message);
    }

    private void showRules(PlanningSettings rules) {
        scope.setSelectedItem(rules.scope());
        pass.setText(Double.toString(rules.passGrade()));
        expected.setText(Double.toString(rules.expectedGrade()));
        maximum.setText(Integer.toString(rules.maxCourses()));
    }

    private PlanningSettings readRules() {
        int limit;
        try {
            limit = Integer.parseInt(maximum.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Max retake courses must be a positive whole number.");
        }
        if (limit < 1) throw new IllegalArgumentException("Max retake courses must be at least 1.");
        return new PlanningSettings(number(pass, "Pass grade", 100), number(expected, "Expected retake grade", 100),
                limit, (GpaScope) scope.getSelectedItem());
    }

    private void generate() throws SQLException {
        double goal = number(target, "Target GPA", GpaCalculator.MAX_GPA);
        latestBundle = service.generatePlan(goal, readRules());
        var recommendation = latestBundle.recommendation();
        plans.setRowCount(0);
        for (var plan : recommendation.getPlans()) {
            String courses = plan.getSelectedCourses().stream().map(AcademicRecord::getCourseCode)
                    .collect(Collectors.joining(", "));
            plans.addRow(new Object[]{courses.isEmpty() ? "(none)" : courses, display(plan.getBaselineGpa()),
                    display(plan.getProjectedGpa()), display(plan.getImprovement())});
        }
        result.setText(recommendation.getStatus() + "     Scope: " + recommendation.getScope()
                + "     Baseline GPA: " + display(latestBundle.baselineGpa()) + "     Target GPA: " + goal);
        status.setText("Generated " + plans.getRowCount() + " plan(s).");
    }

    private void requireBundle() {
        if (latestBundle == null) throw new IllegalStateException("Generate a plan first.");
    }

    private void saveSnapshot() throws SQLException {
        requireBundle();
        int id = service.savePlanSnapshot(latestBundle);
        reloadHistory();
        status.setText("Saved snapshot " + id + ".");
    }

    private void reloadHistory() throws SQLException {
        var saved = service.listSavedPlans();
        history.setRowCount(0);
        for (var entry : saved) {
            var snapshot = entry.snapshot();
            history.addRow(new Object[]{entry.id(), entry.createdAt(), snapshot.scope(), snapshot.baselineGpa(),
                    snapshot.targetGpa(), snapshot.projectedGpa(), snapshot.status(), snapshot.selectedCourses()});
        }
    }

    private void deleteSnapshot() throws SQLException {
        int selected = historyTable.getSelectedRow();
        if (selected < 0) throw new IllegalArgumentException("Select a snapshot in the history table first.");
        int id = (Integer) history.getValueAt(historyTable.convertRowIndexToModel(selected), 0);
        boolean deleted = service.deleteSavedPlan(id);
        reloadHistory();
        status.setText(deleted ? "Deleted snapshot " + id + "." : "This snapshot was already deleted.");
    }

    private void export() throws IOException {
        requireBundle();
        JFileChooser picker = new JFileChooser();
        picker.setSelectedFile(new java.io.File("analysis-report.txt"));
        if (picker.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            var path = picker.getSelectedFile().toPath();
            if (java.nio.file.Files.exists(path) && JOptionPane.showConfirmDialog(this,
                    "Replace the existing file?", "Export TXT Report", JOptionPane.YES_NO_OPTION)
                    != JOptionPane.YES_OPTION) return;
            service.exportAnalysisReport(path, latestBundle);
            status.setText("Exported report to " + path);
        }
    }
}
