package edu.academic.analysis.ui;

import edu.academic.analysis.ProgrammeCourse;
import edu.academic.analysis.StudyProgramme;
import edu.academic.analysis.service.AcademicDataListener;
import edu.academic.analysis.service.RecordProgrammeService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelEvent;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

/**
 * Tab 2: Apple-inspired Study Programme view with inline checkbox toggling
 * for Major/Relevant course classification.
 */
public final class ProgrammePanel extends JPanel implements AcademicDataListener {
    private final RecordProgrammeService service;
    private final DefaultTableModel tableModel;
    private final JTable programmeTable;

    private final JLabel totalCoursesValue = new JLabel("0");
    private final JLabel relevantCoursesValue = new JLabel("0");
    private final JLabel totalCreditsValue = new JLabel("0.0");

    private final JTextField searchField = UiTheme.createTextField(18);
    private final JCheckBox relevantOnlyCheck = UiTheme.createCheckBox("Major / Relevant only");

    private boolean refreshing;

    public ProgrammePanel(RecordProgrammeService service) {
        this.service = service;
        this.service.addListener(this);

        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        // Top section: Page header + 3 frosted KPI cards
        JPanel topStack = new JPanel(new BorderLayout(0, 12));
        topStack.setOpaque(false);
        topStack.add(buildHeader(), BorderLayout.NORTH);
        topStack.add(buildKpiRow(), BorderLayout.CENTER);
        add(topStack, BorderLayout.NORTH);

        // Table with inline Boolean checkbox in column 4
        String[] columns = {"Course Code", "Course Name", "Credits", "Category", "Major / Relevant"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 4 ? Boolean.class : Object.class;
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4;
            }
        };
        programmeTable = new JTable(tableModel);
        programmeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTheme.styleTable(programmeTable);
        configureTableColumns();

        add(buildTableCard(), BorderLayout.CENTER);

        bindEvents();
        refreshTable();
    }

    private JPanel buildHeader() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton importBtn = UiTheme.createPrimaryButton("Import XLSX");
        JButton clearBtn = UiTheme.createDangerButton("Clear Programme");

        importBtn.addActionListener(e -> handleImportXlsx());
        clearBtn.addActionListener(e -> handleClear());

        actions.add(importBtn);
        actions.add(clearBtn);

        return UiTheme.createPageHeader(
                "Study Programme",
                "Import curriculum plans and toggle Major/Relevant checkboxes to update Major GPA live",
                actions);
    }

    private JPanel buildKpiRow() {
        JPanel row = new JPanel(new GridLayout(1, 3, 12, 0));
        row.setOpaque(false);

        relevantCoursesValue.setForeground(UiTheme.ACCENT_BLUE);

        row.add(UiTheme.createKpiCard("Programme Courses", totalCoursesValue, "Loaded in Derby DB"));
        row.add(UiTheme.createKpiCard("Major / Relevant", relevantCoursesValue, "Counted in Major GPA"));
        row.add(UiTheme.createKpiCard("Total Credits", totalCreditsValue, "Across loaded curriculum"));
        return row;
    }

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createContentCard(new BorderLayout(0, 10), 16);

        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftTools.setOpaque(false);
        JLabel searchLbl = new JLabel("Filter");
        searchLbl.setFont(UiTheme.FONT_SMALL_BOLD);
        searchLbl.setForeground(UiTheme.TEXT_SECONDARY);
        JButton clearFilterBtn = UiTheme.createSecondaryButton("Clear Filter");
        clearFilterBtn.addActionListener(e -> {
            searchField.setText("");
            relevantOnlyCheck.setSelected(false);
            refreshTable();
        });

        leftTools.add(searchLbl);
        leftTools.add(searchField);
        leftTools.add(relevantOnlyCheck);
        leftTools.add(clearFilterBtn);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        footer.setOpaque(false);
        JLabel tipLabel = new JLabel("Tip: Click any checkbox to toggle Major GPA inclusion immediately");
        tipLabel.setFont(UiTheme.FONT_CAPTION);
        tipLabel.setForeground(UiTheme.TEXT_SECONDARY);
        footer.add(tipLabel);

        card.add(leftTools, BorderLayout.NORTH);
        card.add(UiTheme.wrapTable(programmeTable), BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private void configureTableColumns() {
        TableColumnModel cm = programmeTable.getColumnModel();
        cm.getColumn(0).setPreferredWidth(120);
        cm.getColumn(1).setPreferredWidth(260);
        cm.getColumn(2).setPreferredWidth(80);
        cm.getColumn(3).setPreferredWidth(180);
        cm.getColumn(4).setPreferredWidth(120);
    }

    private void bindEvents() {
        searchField.getDocument().addDocumentListener(new DocumentListener() {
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
        relevantOnlyCheck.addActionListener(e -> refreshTable());

        tableModel.addTableModelListener(e -> {
            if (refreshing || e.getType() != TableModelEvent.UPDATE || e.getColumn() != 4) {
                return;
            }
            int row = e.getFirstRow();
            if (row < 0 || row >= tableModel.getRowCount()) {
                return;
            }
            String courseCode = (String) tableModel.getValueAt(row, 0);
            boolean relevant = Boolean.TRUE.equals(tableModel.getValueAt(row, 4));
            try {
                service.updateCourseRelevance(courseCode, relevant);
            } catch (SQLException ex) {
                showError("Failed to update relevance: " + ex.getMessage());
                refreshTable();
            }
        });
    }

    @Override
    public void onAcademicDataChanged() {
        SwingUtilities.invokeLater(this::refreshTable);
    }

    private void refreshTable() {
        refreshing = true;
        try {
            List<ProgrammeCourse> courses = service.listProgrammeCourses();
            String keyword = searchField.getText().trim().toLowerCase(Locale.ROOT);
            boolean onlyRelevant = relevantOnlyCheck.isSelected();

            tableModel.setRowCount(0);
            long relevantCount = 0;
            double creditSum = 0.0;

            for (ProgrammeCourse c : courses) {
                if (c.isRelevant()) {
                    relevantCount++;
                }
                creditSum += c.getCredits();

                if (onlyRelevant && !c.isRelevant()) {
                    continue;
                }
                if (!keyword.isEmpty() && !matchesKeyword(c, keyword)) {
                    continue;
                }
                tableModel.addRow(new Object[]{
                    c.getCourseCode(),
                    c.getCourseName(),
                    c.getCredits(),
                    c.getCategory(),
                    c.isRelevant()
                });
            }

            totalCoursesValue.setText(String.valueOf(courses.size()));
            relevantCoursesValue.setText(String.valueOf(relevantCount));
            totalCreditsValue.setText(String.format("%.1f", creditSum));
        } catch (SQLException ex) {
            showError("Database error: " + ex.getMessage());
        } finally {
            refreshing = false;
        }
    }

    private static boolean matchesKeyword(ProgrammeCourse course, String keyword) {
        return course.getCourseCode().toLowerCase(Locale.ROOT).contains(keyword)
                || course.getCourseName().toLowerCase(Locale.ROOT).contains(keyword)
                || course.getCategory().toLowerCase(Locale.ROOT).contains(keyword);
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
