package edu.academic.analysis.ui;

import edu.academic.analysis.AcademicRecord;
import edu.academic.analysis.GpaSummary;
import edu.academic.analysis.dao.PersistedRecord;
import edu.academic.analysis.service.AcademicDataListener;
import edu.academic.analysis.service.RecordProgrammeService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

/**
 * Tab 1: Apple-inspired Master-Detail view for Academic Records & live GPA KPIs.
 */
public final class RecordsPanel extends JPanel implements AcademicDataListener {
    private final RecordProgrammeService service;
    private final DefaultTableModel tableModel;
    private final JTable recordsTable;

    private final JLabel overallGpaValue = new JLabel("N/A");
    private final JLabel majorGpaValue = new JLabel("N/A");
    private final JLabel totalAttemptsValue = new JLabel("0");
    private final JLabel failedCountValue = new JLabel("0");
    private final JLabel tableCountLabel = new JLabel("Showing 0 record(s)");

    private final JTextField filterField = UiTheme.createTextField(14);
    private final JCheckBox failedOnlyCheck = UiTheme.createCheckBox("Failed only");

    private final UiTheme.PillBadge modeBadge = UiTheme.createPillBadge(
            "Add New", UiTheme.ACCENT_BLUE_SOFT, UiTheme.ACCENT_BLUE);
    private final JTextField codeField = UiTheme.createTextField(16);
    private final JTextField nameField = UiTheme.createTextField(16);
    private final JTextField creditsField = UiTheme.createTextField(8);
    private final JTextField gradeField = UiTheme.createTextField(8);

    private final JButton updateBtn = UiTheme.createSecondaryButton("Update Selected");
    private final JButton deleteBtn = UiTheme.createDangerButton("Delete Selected");

    private Integer selectedRecordId;

    public RecordsPanel(RecordProgrammeService service) {
        this.service = service;
        this.service.addListener(this);

        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        // Top section: Page header + 4 frosted KPI cards
        JPanel topStack = new JPanel(new BorderLayout(0, 12));
        topStack.setOpaque(false);
        topStack.add(buildHeader(), BorderLayout.NORTH);
        topStack.add(buildKpiRow(), BorderLayout.CENTER);
        add(topStack, BorderLayout.NORTH);

        // Table setup
        String[] columns = {"ID", "Course Code", "Course Name", "Credits", "Grade", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recordsTable = new JTable(tableModel);
        recordsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTheme.styleTable(recordsTable);
        configureTableColumns();

        // Main Master-Detail body
        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(buildTableCard(), BorderLayout.CENTER);
        body.add(buildInspectorCard(), BorderLayout.EAST);
        add(body, BorderLayout.CENTER);

        bindEvents();
        updateSelectionState(null);
        refreshTable();
    }

    private JPanel buildHeader() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton sampleBtn = UiTheme.createSecondaryButton("Load Sample Data");
        JButton importBtn = UiTheme.createSecondaryButton("Import CSV");
        JButton exportBtn = UiTheme.createSecondaryButton("Export CSV");

        sampleBtn.addActionListener(e -> handleLoadSample());
        importBtn.addActionListener(e -> handleImportCsv());
        exportBtn.addActionListener(e -> handleExportCsv());

        actions.add(sampleBtn);
        actions.add(importBtn);
        actions.add(exportBtn);

        return UiTheme.createPageHeader(
                "Academic Records & GPA",
                "Track course attempts, filter transcripts, and monitor live Derby-persisted GPA metrics",
                actions);
    }

    private JPanel buildKpiRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 12, 0));
        row.setOpaque(false);

        overallGpaValue.setForeground(UiTheme.ACCENT_BLUE);

        row.add(UiTheme.createKpiCard("Overall GPA", overallGpaValue, "Effective best attempt"));
        row.add(UiTheme.createKpiCard("Major GPA", majorGpaValue, "Relevant programme courses"));
        row.add(UiTheme.createKpiCard("Recorded Attempts", totalAttemptsValue, "Saved in Derby DB"));
        row.add(UiTheme.createKpiCard("Failed Attempts", failedCountValue, "Below pass threshold"));
        return row;
    }

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createContentCard(new BorderLayout(0, 10), 16);

        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftTools.setOpaque(false);
        JLabel searchLbl = new JLabel("Search");
        searchLbl.setFont(UiTheme.FONT_SMALL_BOLD);
        searchLbl.setForeground(UiTheme.TEXT_SECONDARY);
        JButton clearFilterBtn = UiTheme.createSecondaryButton("Clear Filter");
        clearFilterBtn.addActionListener(e -> {
            filterField.setText("");
            failedOnlyCheck.setSelected(false);
            refreshTable();
        });

        leftTools.add(searchLbl);
        leftTools.add(filterField);
        leftTools.add(failedOnlyCheck);
        leftTools.add(clearFilterBtn);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        footer.setOpaque(false);
        tableCountLabel.setFont(UiTheme.FONT_CAPTION);
        tableCountLabel.setForeground(UiTheme.TEXT_SECONDARY);
        footer.add(tableCountLabel);

        card.add(leftTools, BorderLayout.NORTH);
        card.add(UiTheme.wrapTable(recordsTable), BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildInspectorCard() {
        JPanel card = UiTheme.createContentCard(new BorderLayout(0, 14), 18);
        card.setPreferredSize(new Dimension(326, 0));

        // Inspector title + mode badge
        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        JLabel heading = new JLabel("Record Inspector");
        heading.setFont(UiTheme.FONT_SECTION_TITLE);
        heading.setForeground(UiTheme.TEXT_PRIMARY);
        titleRow.add(heading, BorderLayout.WEST);
        titleRow.add(modeBadge, BorderLayout.EAST);

        // Form fields
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel hint = new JLabel("<html>Select a row on the left to auto-fill and edit, "
                + "or enter a new course attempt below.</html>");
        hint.setFont(UiTheme.FONT_CAPTION);
        hint.setForeground(UiTheme.TEXT_SECONDARY);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(hint);
        form.add(Box.createVerticalStrut(14));

        addFormField(form, "Course Code", codeField);
        form.add(Box.createVerticalStrut(10));
        addFormField(form, "Course Name", nameField);
        form.add(Box.createVerticalStrut(10));

        JPanel numericRow = new JPanel(new GridLayout(1, 2, 10, 0));
        numericRow.setOpaque(false);
        numericRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        numericRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JPanel creditsBox = new JPanel();
        creditsBox.setOpaque(false);
        creditsBox.setLayout(new BoxLayout(creditsBox, BoxLayout.Y_AXIS));
        addFormField(creditsBox, "Credits", creditsField);

        JPanel gradeBox = new JPanel();
        gradeBox.setOpaque(false);
        gradeBox.setLayout(new BoxLayout(gradeBox, BoxLayout.Y_AXIS));
        addFormField(gradeBox, "Grade (0–100)", gradeField);

        numericRow.add(creditsBox);
        numericRow.add(gradeBox);
        form.add(numericRow);
        form.add(Box.createVerticalStrut(18));

        // Primary & edit actions
        JButton addBtn = UiTheme.createPrimaryButton("Add Record");
        addBtn.addActionListener(e -> handleAdd());
        addBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        addBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JPanel secondaryRow = new JPanel(new GridLayout(1, 2, 8, 0));
        secondaryRow.setOpaque(false);
        secondaryRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        secondaryRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        JButton clearFormBtn = UiTheme.createSecondaryButton("New / Clear");
        clearFormBtn.addActionListener(e -> clearSelectionAndInputs());
        updateBtn.addActionListener(e -> handleUpdate());

        secondaryRow.add(updateBtn);
        secondaryRow.add(clearFormBtn);

        form.add(addBtn);
        form.add(Box.createVerticalStrut(8));
        form.add(secondaryRow);

        // Bottom destructive actions
        JPanel dangerSection = new JPanel();
        dangerSection.setOpaque(false);
        dangerSection.setLayout(new BoxLayout(dangerSection, BoxLayout.Y_AXIS));

        JSeparator sep = new JSeparator();
        sep.setForeground(UiTheme.DIVIDER);
        dangerSection.add(sep);
        dangerSection.add(Box.createVerticalStrut(12));

        JPanel dangerRow = new JPanel(new GridLayout(1, 2, 8, 0));
        dangerRow.setOpaque(false);
        JButton clearAllBtn = UiTheme.createDangerButton("Clear All");
        deleteBtn.addActionListener(e -> handleDelete());
        clearAllBtn.addActionListener(e -> handleClear());
        dangerRow.add(deleteBtn);
        dangerRow.add(clearAllBtn);
        dangerSection.add(dangerRow);

        card.add(titleRow, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(dangerSection, BorderLayout.SOUTH);
        return card;
    }

    private static void addFormField(JPanel container, String label, JTextField field) {
        container.add(UiTheme.createFieldLabel(label));
        container.add(Box.createVerticalStrut(5));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        container.add(field);
    }

    private void configureTableColumns() {
        TableColumnModel cm = recordsTable.getColumnModel();
        cm.getColumn(0).setPreferredWidth(46);
        cm.getColumn(0).setMaxWidth(64);
        cm.getColumn(1).setPreferredWidth(105);
        cm.getColumn(2).setPreferredWidth(210);
        cm.getColumn(3).setPreferredWidth(68);
        cm.getColumn(4).setPreferredWidth(72);
        cm.getColumn(5).setPreferredWidth(84);

        cm.getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
                wrapper.setOpaque(true);
                wrapper.setBackground(isSelected
                        ? UiTheme.TABLE_SELECTION_BG
                        : (row % 2 == 0 ? Color.WHITE : new Color(250, 251, 254)));
                boolean passed = "Pass".equals(value);
                UiTheme.PillBadge badge = UiTheme.createPillBadge(
                        passed ? "Pass" : "Fail",
                        passed ? UiTheme.SUCCESS_BG : UiTheme.DANGER_BG,
                        passed ? UiTheme.SUCCESS_FG : UiTheme.DANGER_FG);
                wrapper.add(badge);
                return wrapper;
            }
        });
    }

    private void bindEvents() {
        filterField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshTable();
            }
        });
        failedOnlyCheck.addActionListener(e -> refreshTable());

        recordsTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            int row = recordsTable.getSelectedRow();
            if (row < 0) {
                updateSelectionState(null);
                return;
            }
            Integer id = (Integer) tableModel.getValueAt(row, 0);
            codeField.setText(String.valueOf(tableModel.getValueAt(row, 1)));
            nameField.setText(String.valueOf(tableModel.getValueAt(row, 2)));
            creditsField.setText(String.valueOf(tableModel.getValueAt(row, 3)));
            gradeField.setText(String.valueOf(tableModel.getValueAt(row, 4)));
            updateSelectionState(id);
        });
    }

    private void updateSelectionState(Integer recordId) {
        this.selectedRecordId = recordId;
        boolean editing = recordId != null;
        updateBtn.setEnabled(editing);
        deleteBtn.setEnabled(editing);
        if (editing) {
            modeBadge.updateBadge("Editing #" + recordId, UiTheme.WARNING_BG, UiTheme.WARNING_FG);
        } else {
            modeBadge.updateBadge("Add New", UiTheme.ACCENT_BLUE_SOFT, UiTheme.ACCENT_BLUE);
        }
    }

    @Override
    public void onAcademicDataChanged() {
        SwingUtilities.invokeLater(this::refreshTable);
    }

    private void refreshTable() {
        try {
            double passGrade = service.getPassGrade();
            List<PersistedRecord> filtered = service.listRecords(
                    filterField.getText(), failedOnlyCheck.isSelected());
            List<PersistedRecord> allRecords = service.listRecords("", false);

            tableModel.setRowCount(0);
            for (PersistedRecord item : filtered) {
                AcademicRecord r = item.getRecord();
                tableModel.addRow(new Object[]{
                    item.getRecordId(),
                    r.getCourseCode(),
                    r.getCourseName(),
                    r.getCredits(),
                    r.getGrade(),
                    r.getGrade() >= passGrade ? "Pass" : "Fail"
                });
            }
            tableCountLabel.setText("Showing " + filtered.size() + " of " + allRecords.size() + " record(s)");

            long failedCount = allRecords.stream()
                    .filter(item -> item.getRecord().getGrade() < passGrade)
                    .count();
            totalAttemptsValue.setText(String.valueOf(allRecords.size()));
            failedCountValue.setText(String.valueOf(failedCount));
            failedCountValue.setForeground(failedCount > 0 ? UiTheme.DANGER_FG : UiTheme.SUCCESS_FG);

            GpaSummary summary = service.calculateGpaSummary();
            String overall = summary.getOverallGpa()
                    .stream().mapToObj(v -> String.format("%.3f", v)).findFirst().orElse("N/A");
            String major = summary.getMajorGpa()
                    .stream().mapToObj(v -> String.format("%.3f", v)).findFirst().orElse("N/A");
            overallGpaValue.setText(overall);
            majorGpaValue.setText(major);
        } catch (SQLException ex) {
            showError("Database error: " + ex.getMessage());
        }
    }

    private void handleAdd() {
        try {
            double credits = Double.parseDouble(creditsField.getText().trim());
            double grade = Double.parseDouble(gradeField.getText().trim());
            service.addRecord(codeField.getText(), nameField.getText(), credits, grade);
            clearSelectionAndInputs();
        } catch (NumberFormatException ex) {
            showError("Credits and Grade must be valid numbers.");
        } catch (IllegalArgumentException | NullPointerException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to save record: " + ex.getMessage());
        }
    }

    private void handleUpdate() {
        if (selectedRecordId == null) {
            showError("Please select a row in the table to update.");
            return;
        }
        try {
            double credits = Double.parseDouble(creditsField.getText().trim());
            double grade = Double.parseDouble(gradeField.getText().trim());
            service.updateRecord(
                    selectedRecordId, codeField.getText(), nameField.getText(), credits, grade);
            clearSelectionAndInputs();
        } catch (NumberFormatException ex) {
            showError("Credits and Grade must be valid numbers.");
        } catch (IllegalArgumentException | NullPointerException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to update record: " + ex.getMessage());
        }
    }

    private void handleDelete() {
        if (selectedRecordId == null) {
            showError("Please select a row to delete.");
            return;
        }
        try {
            service.deleteRecord(selectedRecordId);
            clearSelectionAndInputs();
        } catch (SQLException ex) {
            showError("Failed to delete record: " + ex.getMessage());
        }
    }

    private void handleClear() {
        int choice = JOptionPane.showConfirmDialog(
                this, "Clear all academic records?", "Confirm Clear", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            try {
                service.clearRecords();
                clearSelectionAndInputs();
            } catch (SQLException ex) {
                showError("Failed to clear records: " + ex.getMessage());
            }
        }
    }

    private void handleImportCsv() {
        JFileChooser chooser = new JFileChooser(".");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            try {
                int count = service.importRecords(path);
                JOptionPane.showMessageDialog(
                        this, "Imported " + count + " record(s) into Derby database.");
            } catch (IOException | IllegalArgumentException | SQLException ex) {
                showError("CSV import failed: " + ex.getMessage());
            }
        }
    }

    private void handleExportCsv() {
        JFileChooser chooser = new JFileChooser(".");
        chooser.setSelectedFile(new java.io.File("saved-records.csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            try {
                service.exportRecords(path);
                JOptionPane.showMessageDialog(this, "Exported records to " + path);
            } catch (IOException | SQLException ex) {
                showError("CSV export failed: " + ex.getMessage());
            }
        }
    }

    private void handleLoadSample() {
        try {
            service.loadSampleData();
            clearSelectionAndInputs();
            JOptionPane.showMessageDialog(this, "Sample records and study programme loaded.");
        } catch (IOException | SQLException ex) {
            showError("Failed to load sample data: " + ex.getMessage());
        }
    }

    private void clearSelectionAndInputs() {
        recordsTable.clearSelection();
        codeField.setText("");
        nameField.setText("");
        creditsField.setText("");
        gradeField.setText("");
        updateSelectionState(null);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Input / System Error", JOptionPane.ERROR_MESSAGE);
    }
}
