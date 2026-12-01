package edu.academic.analysis;

import edu.academic.analysis.dao.AcademicRecordDao;
import edu.academic.analysis.dao.DBManager;
import edu.academic.analysis.dao.ProgrammeDao;
import edu.academic.analysis.dao.SettingsDao;
import edu.academic.analysis.service.RecordProgrammeService;
import edu.academic.analysis.ui.MainFrame;
import edu.academic.analysis.ui.ProgrammePanel;
import edu.academic.analysis.ui.RecordsPanel;
import java.awt.BorderLayout;
import java.io.IOException;
import java.sql.SQLException;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Application entry point. Launches the Swing GUI by default, or the legacy CUI
 * when {@code --cui} is passed.
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws SQLException {
        DBManager dbManager = DBManager.getInstance();
        dbManager.initialize();

        if (args.length > 0 && "--cui".equalsIgnoreCase(args[0])) {
            new AcademicAnalysisCUI().run();
            return;
        }

        RecordProgrammeService recordProgrammeService = new RecordProgrammeService(
                new AcademicRecordDao(dbManager),
                new ProgrammeDao(dbManager),
                new SettingsDao(dbManager));
        try {
            recordProgrammeService.initializeSampleDataIfFirstRun();
        } catch (IOException ex) {
            System.err.println("Initial sample data seeding skipped: " + ex.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            try {
                RecordsPanel recordsPanel = new RecordsPanel(recordProgrammeService);
                ProgrammePanel programmePanel = new ProgrammePanel(recordProgrammeService);
                JPanel whatIfPlaceholder = createPlaceholderPanel(
                        "What-If Diagnosis Panel (to be integrated from teammate)");
                JPanel plannerPlaceholder = createPlaceholderPanel(
                        "Retake Planner & History Panel (to be integrated from teammate)");
                MainFrame frame = new MainFrame(
                        recordsPanel, programmePanel, whatIfPlaceholder, plannerPlaceholder);
                frame.setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Failed to start GUI: " + ex.getMessage(),
                        "Startup Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static JPanel createPlaceholderPanel(String text) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel(text, SwingConstants.CENTER), BorderLayout.CENTER);
        return panel;
    }
}
