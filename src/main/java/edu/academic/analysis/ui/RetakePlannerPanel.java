package edu.academic.analysis.ui;

import edu.academic.analysis.AcademicRecord;
import edu.academic.analysis.GpaCalculator;
import edu.academic.analysis.GpaScope;
import edu.academic.analysis.service.AcademicDataListener;
import edu.academic.analysis.service.DiagnosisPlanService;
import edu.academic.analysis.service.GeneratedPlanBundle;
import edu.academic.analysis.service.PlanningSettings;
import edu.academic.analysis.RecommendationStatus;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import static edu.academic.analysis.ui.UiTheme.*;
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
    private final JComboBox<GpaScope> scope = scopeBox();
    private final JTextField target = createTextField(5);
    private final JTextField maximum = createTextField(4);
    private final JTextField pass = createTextField(5);
    private final JTextField expected = createTextField(5);
    private final JLabel status = caption("");
    private final JLabel baseline = new JLabel("—");
    private final JLabel goalValue = new JLabel("—");
    private final JLabel best = new JLabel("—");
    private final JLabel historyCount = caption("");
    private final PillBadge badge = createPillBadge("Ready", ACCENT_BLUE_SOFT, ACCENT_BLUE);
    private static final DateTimeFormatter HISTORY_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final DefaultTableModel plans = table("Selected Courses", "Baseline GPA", "Projected GPA", "Improvement");
    private final DefaultTableModel history = table("ID", "Created At", "Scope", "Baseline", "Target",
            "Projected", "Status", "Selected Courses");
    private final JTable historyTable = new JTable(history) {
        @Override public String getToolTipText(MouseEvent event) {
            int row = rowAtPoint(event.getPoint());
            int col = columnAtPoint(event.getPoint());
            return row < 0 || col < 0 ? null : Objects.toString(getValueAt(row, col), "");
        }
    };

    public RetakePlannerPanel() { this(new DiagnosisPlanService()); }

    public RetakePlannerPanel(DiagnosisPlanService service) {
        this.service = Objects.requireNonNull(service);
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));
        add(buildTop(), BorderLayout.NORTH);
        JPanel cards = transparent(new GridLayout(2, 1, 0, 12));
        cards.add(buildPlansCard());
        cards.add(buildHistoryCard());
        add(cards);
        add(status, BorderLayout.SOUTH);
        showRules(PlanningSettings.DEFAULTS);
        try {
            showRules(service.loadSettings());
            refreshData();
        } catch (SQLException | IllegalArgumentException ex) {
            refreshData();
            status.setText(errorMessage(ex));
        }
        scope.addActionListener(event -> refreshData());
    }

    private JPanel buildTop() {
        JPanel top = transparent(new BorderLayout(0, 12));
        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(wireAction(createSecondaryButton("Save Rules"), status, () -> {
            service.saveSettings(readRules());
            status.setText("Rules saved.");
        }));
        actions.add(wireAction(createPrimaryButton("Generate Plan"), status, this::generate));
        top.add(createPageHeader("Retake Planner & History",
                "Configure planning rules, generate optimal retake plans, and manage Derby-persisted snapshots",
                actions), BorderLayout.NORTH);
        JPanel kpis = transparent(new GridLayout(1, 3, 12, 0));
        kpis.add(createKpiCard("Baseline GPA", baseline, "Current scope GPA"));
        kpis.add(createKpiCard("Target GPA", goalValue, "Goal for generated plan"));
        kpis.add(createKpiCard("Best Projected GPA", best, "Top recommended plan"));
        baseline.setForeground(ACCENT_BLUE);
        top.add(kpis);
        JPanel rules = createGlassCard(new FlowLayout(FlowLayout.LEFT, 10, 4), 8);
        field(rules, "Scope", scope);
        field(rules, "Target GPA", target);
        field(rules, "Max Courses", maximum);
        field(rules, "Pass Grade", pass);
        field(rules, "Expected Grade", expected);
        top.add(rules, BorderLayout.SOUTH);
        return top;
    }

    private JPanel sectionHeader(String title, JLabel detail, JPanel actions) {
        JPanel header = transparent(new BorderLayout());
        JPanel labels = transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        JLabel heading = new JLabel(title);
        heading.setFont(FONT_SECTION_TITLE);
        heading.setForeground(TEXT_PRIMARY);
        labels.add(heading);
        labels.add(Box.createHorizontalStrut(10));
        labels.add(detail);
        header.add(labels, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildPlansCard() {
        JPanel card = createContentCard(new BorderLayout(0, 10), 16);
        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(wireAction(createSecondaryButton("Save Snapshot"), status, this::saveSnapshot));
        actions.add(wireAction(createSecondaryButton("Export TXT Report"), status, this::export));
        card.add(sectionHeader("Recommended Plans", badge, actions), BorderLayout.NORTH);
        JTable table = new JTable(plans);
        styleTable(table);
        widths(table, 360, 120, 120, 120);
        card.add(wrapTable(table));
        return card;
    }

    private JPanel buildHistoryCard() {
        JPanel card = createContentCard(new BorderLayout(0, 10), 16);
        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(wireAction(createDangerButton("Delete Selected"), status, this::deleteSnapshot));
        card.add(sectionHeader("Saved Plan History", historyCount, actions), BorderLayout.NORTH);
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        styleTable(historyTable);
        widths(historyTable, 44, 148, 88, 78, 74, 82, 176, 260);
        historyTable.getColumnModel().getColumn(0).setMaxWidth(52);
        historyTable.getColumnModel().getColumn(1).setMinWidth(142);
        historyTable.getColumnModel().getColumn(2).setMinWidth(82);
        historyTable.getColumnModel().getColumn(6).setMinWidth(168);
        card.add(wrapTable(historyTable));
        return card;
    }

    @Override
    public void onAcademicDataChanged() {
        Runnable update = () -> refresh("Academic data updated. Click Generate Plan to recalculate.");
        if (SwingUtilities.isEventDispatchThread()) update.run();
        else SwingUtilities.invokeLater(update);
    }

    public void refreshData() {
        refresh("Click Generate Plan to calculate recommendations.");
    }

    private void refresh(String message) {
        boolean hadPlan = latestBundle != null;
        latestBundle = null;
        plans.setRowCount(0);
        goalValue.setText("—");
        best.setText("—");
        best.setForeground(TEXT_PRIMARY);
        if (hadPlan) badge.updateBadge("Data Changed — Regenerate", WARNING_BG, WARNING_FG);
        else badge.updateBadge("Ready", ACCENT_BLUE_SOFT, ACCENT_BLUE);
        baseline.setText("—");
        try {
            baseline.setText(display(service.currentGpa((GpaScope) scope.getSelectedItem())));
        } catch (SQLException | IllegalStateException | IllegalArgumentException ex) {
            message = errorMessage(ex);
        }
        try {
            reloadHistory();
        } catch (SQLException ex) {
            message += " History: " + errorMessage(ex);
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
                    display(plan.getProjectedGpa()), displaySigned(plan.getImprovement())});
        }
        var outcome = recommendation.getStatus();
        boolean reached = outcome != RecommendationStatus.NOT_REACHED_WITHIN_LIMIT;
        badge.updateBadge(statusLabel(outcome), reached ? SUCCESS_BG : WARNING_BG, reached ? SUCCESS_FG : WARNING_FG);
        baseline.setText(display(latestBundle.baselineGpa()));
        goalValue.setText(display(goal));
        best.setText(display(recommendation.getPlans().isEmpty() ? latestBundle.baselineGpa()
                : recommendation.getPlans().get(0).getProjectedGpa()));
        best.setForeground(reached ? SUCCESS_FG : WARNING_FG);
        status.setText(outcome == RecommendationStatus.ALREADY_MET
                ? "Target GPA is already met — no retakes required."
                : "Generated " + plans.getRowCount() + " plan(s).");
    }

    private static String statusLabel(RecommendationStatus outcome) {
        return switch (outcome) {
            case ALREADY_MET -> "Target Already Met";
            case TARGET_REACHED -> "Target Reached";
            case NOT_REACHED_WITHIN_LIMIT -> "Not Reached Within Limit";
        };
    }

    private static String statusLabel(String rawStatus) {
        for (var outcome : RecommendationStatus.values()) {
            if (outcome.name().equals(rawStatus)) return statusLabel(outcome);
        }
        return rawStatus;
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
            history.addRow(new Object[]{entry.id(), HISTORY_TIME.format(entry.createdAt()), snapshot.scope(), display(snapshot.baselineGpa()),
                    display(snapshot.targetGpa()), display(snapshot.projectedGpa()),
                    statusLabel(snapshot.status()), snapshot.selectedCourses()});
        }
        historyCount.setText(saved.size() + " snapshot(s)");
    }

    private void deleteSnapshot() throws SQLException {
        int selected = historyTable.getSelectedRow();
        if (selected < 0) throw new IllegalArgumentException("Select a snapshot in the history table first.");
        int id = (Integer) history.getValueAt(historyTable.convertRowIndexToModel(selected), 0);
        if (!GraphicsEnvironment.isHeadless() && JOptionPane.showConfirmDialog(this,
                "Delete saved snapshot #" + id + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION)
                != JOptionPane.YES_OPTION) return;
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
