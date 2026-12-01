package edu.academic.analysis.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

/**
 * Main application window hosting the four functional Swing tabs.
 */
public final class MainFrame extends JFrame {

    public MainFrame(
            JPanel recordsPanel,
            JPanel programmePanel,
            JPanel whatIfPanel,
            JPanel retakePlannerPanel) {
        super("Academic Performance Analysis & Retake Planning System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 660));
        setPreferredSize(new Dimension(1100, 720));

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("1. Academic Records & GPA", recordsPanel);
        tabbedPane.addTab("2. Study Programme", programmePanel);
        tabbedPane.addTab("3. What-If Diagnosis", whatIfPanel);
        tabbedPane.addTab("4. Retake Planner & History", retakePlannerPanel);

        setLayout(new BorderLayout());
        add(tabbedPane, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);
    }
}
