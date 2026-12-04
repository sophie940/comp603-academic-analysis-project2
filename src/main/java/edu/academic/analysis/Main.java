package edu.academic.analysis;

import edu.academic.analysis.dao.AcademicRecordDao;
import edu.academic.analysis.dao.DBManager;
import edu.academic.analysis.dao.ProgrammeDao;
import edu.academic.analysis.dao.SettingsDao;
import edu.academic.analysis.service.DiagnosisPlanService;
import edu.academic.analysis.service.RecordProgrammeService;
import edu.academic.analysis.ui.MainFrame;
import edu.academic.analysis.ui.ProgrammePanel;
import edu.academic.analysis.ui.RecordsPanel;
import edu.academic.analysis.ui.RetakePlannerPanel;
import edu.academic.analysis.ui.WhatIfPanel;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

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

        DiagnosisPlanService diagnosisPlanService = new DiagnosisPlanService(dbManager);
        Locale.setDefault(Locale.ENGLISH);
        JComponent.setDefaultLocale(Locale.ENGLISH);
        UIManager.put("OptionPane.yesButtonText", "Yes");
        UIManager.put("OptionPane.noButtonText", "No");
        UIManager.put("OptionPane.okButtonText", "OK");
        UIManager.put("OptionPane.cancelButtonText", "Cancel");

        SwingUtilities.invokeLater(() -> {
            try {
                RecordsPanel recordsPanel = new RecordsPanel(recordProgrammeService);
                ProgrammePanel programmePanel = new ProgrammePanel(recordProgrammeService);
                WhatIfPanel whatIfPanel = new WhatIfPanel(diagnosisPlanService);
                RetakePlannerPanel retakePlannerPanel = new RetakePlannerPanel(diagnosisPlanService);
                recordProgrammeService.addListener(whatIfPanel);
                recordProgrammeService.addListener(retakePlannerPanel);
                MainFrame frame = new MainFrame(
                        recordsPanel, programmePanel, whatIfPanel, retakePlannerPanel);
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
}
