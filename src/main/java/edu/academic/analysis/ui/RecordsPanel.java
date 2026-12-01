package edu.academic.analysis.ui;

import edu.academic.analysis.AcademicRecord;
import edu.academic.analysis.GpaSummary;
import edu.academic.analysis.dao.PersistedRecord;
import edu.academic.analysis.service.AcademicDataListener;
import edu.academic.analysis.service.RecordProgrammeService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 * Initial AI-generated layout for Tab 1: Academic Records & GPA overview.
 */
public final class RecordsPanel extends JPanel implements AcademicDataListener {
    private final RecordProgrammeService service;
    private final DefaultTableModel tableModel;
    private final JTable recordsTable;
    private final JLabel gpaLabel;

    private final JTextField filterField = new JTextField(14);
    private final JCheckBox failedOnlyCheck = new JCheckBox("Failed only");

    private final JTextField codeField = new JTextField(8);
    private final JTextField nameField = new JTextField(16);
    private final JTextField creditsField = new JTextField(5);
    private final JTextField gradeField = new JTextField(5);

    public RecordsPanel(RecordProgrammeService service) {
        this.service = service;
        this.service.addListener(this);

        setLayout(new BorderLayout(8, 8));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        gpaLabel = new JLabel("Overall GPA: N/A | Major GPA: N/A");
        JButton filterBtn = new JButton("Filter");
        JButton resetFilterBtn = new JButton("Show All");
        topPanel.add(gpaLabel);
        topPanel.add(new JLabel("   Search:"));
        topPanel.add(filterField);
        topPanel.add(failedOnlyCheck);
        topPanel.add(filterBtn);
        topPanel.add(resetFilterBtn);
        add(topPanel, BorderLayout.NORTH);

        String[] columns = {"ID", "Course Code", "Course Name", "Credits", "Grade"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recordsTable = new JTable(tableModel);
        recordsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(recordsTable), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottomPanel.add(new JLabel("Code:"));
        bottomPanel.add(codeField);
        bottomPanel.add(new JLabel("Name:"));
        bottomPanel.add(nameField);
        bottomPanel.add(new JLabel("Credits:"));
        bottomPanel.add(creditsField);
        bottomPanel.add(new JLabel("Grade:"));
        bottomPanel.add(gradeField);

        JButton addBtn = new JButton("Add");
        JButton updateBtn = new JButton("Update Selected");
        JButton deleteBtn = new JButton("Delete Selected");
        JButton clearBtn = new JButton("Clear All");
        JButton importBtn = new JButton("Import CSV");
        JButton exportBtn = new JButton("Export CSV");
        JButton sampleBtn = new JButton("Load Sample Data");

        bottomPanel.add(addBtn);
        bottomPanel.add(updateBtn);
        bottomPanel.add(deleteBtn);
        bottomPanel.add(clearBtn);
        bottomPanel.add(importBtn);
        bottomPanel.add(exportBtn);
        bottomPanel.add(sampleBtn);
        add(bottomPanel, BorderLayout.SOUTH);

        filterBtn.addActionListener(e -> refreshTable());
        resetFilterBtn.addActionListener(e -> {
            filterField.setText("");
            failedOnlyCheck.setSelected(false);
            refreshTable();
        });
        addBtn.addActionListener(e -> handleAdd());
        updateBtn.addActionListener(e -> handleUpdate());
        deleteBtn.addActionListener(e -> handleDelete());
        clearBtn.addActionListener(e -> handleClear());
        importBtn.addActionListener(e -> handleImportCsv());
        exportBtn.addActionListener(e -> handleExportCsv());
        sampleBtn.addActionListener(e -> handleLoadSample());

        refreshTable();
    }

    @Override
    public void onAcademicDataChanged() {
        SwingUtilities.invokeLater(this::refreshTable);
    }

    private void refreshTable() {
        try {
            List<PersistedRecord> records = service.listRecords(
                    filterField.getText(), failedOnlyCheck.isSelected());
            tableModel.setRowCount(0);
            for (PersistedRecord item : records) {
                AcademicRecord r = item.getRecord();
                tableModel.addRow(new Object[]{
                    item.getRecordId(),
                    r.getCourseCode(),
                    r.getCourseName(),
                    r.getCredits(),
                    r.getGrade()
                });
            }
            GpaSummary summary = service.calculateGpaSummary();
            String overall = summary.getOverallGpa()
                    .stream().mapToObj(v -> String.format("%.3f", v)).findFirst().orElse("N/A");
            String major = summary.getMajorGpa()
                    .stream().mapToObj(v -> String.format("%.3f", v)).findFirst().orElse("N/A");
            gpaLabel.setText("Overall GPA: " + overall + " | Major GPA: " + major);
        } catch (SQLException ex) {
            showError("Database error: " + ex.getMessage());
        }
    }

    private void handleAdd() {
        try {
            double credits = Double.parseDouble(creditsField.getText().trim());
            double grade = Double.parseDouble(gradeField.getText().trim());
            service.addRecord(codeField.getText(), nameField.getText(), credits, grade);
            clearInputs();
        } catch (NumberFormatException ex) {
            showError("Credits and Grade must be valid numbers.");
        } catch (IllegalArgumentException | NullPointerException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to save record: " + ex.getMessage());
        }
    }

    private void handleUpdate() {
        int row = recordsTable.getSelectedRow();
        if (row < 0) {
            showError("Please select a row in the table to update.");
            return;
        }
        int recordId = (Integer) tableModel.getValueAt(row, 0);
        try {
            double credits = Double.parseDouble(creditsField.getText().trim());
            double grade = Double.parseDouble(gradeField.getText().trim());
            service.updateRecord(
                    recordId, codeField.getText(), nameField.getText(), credits, grade);
            clearInputs();
        } catch (NumberFormatException ex) {
            showError("Credits and Grade must be valid numbers.");
        } catch (IllegalArgumentException | NullPointerException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to update record: " + ex.getMessage());
        }
    }

    private void handleDelete() {
        int row = recordsTable.getSelectedRow();
        if (row < 0) {
            showError("Please select a row to delete.");
            return;
        }
        int recordId = (Integer) tableModel.getValueAt(row, 0);
        try {
            service.deleteRecord(recordId);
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
            JOptionPane.showMessageDialog(this, "Sample records and study programme loaded.");
        } catch (IOException | SQLException ex) {
            showError("Failed to load sample data: " + ex.getMessage());
        }
    }

    private void clearInputs() {
        codeField.setText("");
        nameField.setText("");
        creditsField.setText("");
        gradeField.setText("");
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Input / System Error", JOptionPane.ERROR_MESSAGE);
    }
}
