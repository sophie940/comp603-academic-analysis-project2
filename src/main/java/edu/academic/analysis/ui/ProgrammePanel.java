package edu.academic.analysis.ui;

import edu.academic.analysis.ProgrammeCourse;
import edu.academic.analysis.StudyProgramme;
import edu.academic.analysis.service.AcademicDataListener;
import edu.academic.analysis.service.RecordProgrammeService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 * Initial AI-generated layout for Tab 2: Study Programme management.
 */
public final class ProgrammePanel extends JPanel implements AcademicDataListener {
    private final RecordProgrammeService service;
    private final DefaultTableModel tableModel;
    private final JTable programmeTable;
    private final JLabel statusLabel;

    public ProgrammePanel(RecordProgrammeService service) {
        this.service = service;
        this.service.addListener(this);

        setLayout(new BorderLayout(8, 8));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusLabel = new JLabel("No study programme loaded.");
        JButton importBtn = new JButton("Import XLSX");
        JButton toggleBtn = new JButton("Toggle Major/Relevant");
        JButton clearBtn = new JButton("Clear Programme");
        topPanel.add(statusLabel);
        topPanel.add(importBtn);
        topPanel.add(toggleBtn);
        topPanel.add(clearBtn);
        add(topPanel, BorderLayout.NORTH);

        String[] columns = {"Course Code", "Course Name", "Credits", "Category", "Major/Relevant"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        programmeTable = new JTable(tableModel);
        programmeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(programmeTable), BorderLayout.CENTER);

        importBtn.addActionListener(e -> handleImportXlsx());
        toggleBtn.addActionListener(e -> handleToggleRelevance());
        clearBtn.addActionListener(e -> handleClear());

        refreshTable();
    }

    @Override
    public void onAcademicDataChanged() {
        SwingUtilities.invokeLater(this::refreshTable);
    }

    private void refreshTable() {
        try {
            List<ProgrammeCourse> courses = service.listProgrammeCourses();
            tableModel.setRowCount(0);
            long relevantCount = 0;
            for (ProgrammeCourse c : courses) {
                if (c.isRelevant()) {
                    relevantCount++;
                }
                tableModel.addRow(new Object[]{
                    c.getCourseCode(),
                    c.getCourseName(),
                    c.getCredits(),
                    c.getCategory(),
                    c.isRelevant() ? "Yes" : "No"
                });
            }
            if (courses.isEmpty()) {
                statusLabel.setText("No study programme loaded (Overall GPA only).");
            } else {
                statusLabel.setText("Loaded " + courses.size()
                        + " courses (" + relevantCount + " Major/Relevant).");
            }
        } catch (SQLException ex) {
            showError("Database error: " + ex.getMessage());
        }
    }

    private void handleImportXlsx() {
        JFileChooser chooser = new JFileChooser(".");
        chooser.setFileFilter(new FileNameExtensionFilter("Excel Programme (*.xlsx)", "xlsx"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            try {
                StudyProgramme programme = service.importProgramme(path);
                JOptionPane.showMessageDialog(
                        this, "Imported " + programme.getCourses().size() + " programme course(s).");
            } catch (IOException | IllegalArgumentException | SQLException ex) {
                showError("Programme import failed: " + ex.getMessage());
            }
        }
    }

    private void handleToggleRelevance() {
        int row = programmeTable.getSelectedRow();
        if (row < 0) {
            showError("Please select a programme course first.");
            return;
        }
        String courseCode = (String) tableModel.getValueAt(row, 0);
        boolean current = "Yes".equals(tableModel.getValueAt(row, 4));
        try {
            service.updateCourseRelevance(courseCode, !current);
        } catch (SQLException ex) {
            showError("Failed to update relevance: " + ex.getMessage());
        }
    }

    private void handleClear() {
        int choice = JOptionPane.showConfirmDialog(
                this, "Clear the stored study programme?", "Confirm Clear", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            try {
                service.clearProgramme();
            } catch (SQLException ex) {
                showError("Failed to clear programme: " + ex.getMessage());
            }
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Programme Error", JOptionPane.ERROR_MESSAGE);
    }
}
