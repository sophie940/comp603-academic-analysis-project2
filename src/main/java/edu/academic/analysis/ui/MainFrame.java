package edu.academic.analysis.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Main application window with an Apple-inspired mesh-gradient canvas,
 * floating frosted-glass navigation sidebar, and CardLayout workspace.
 */
public final class MainFrame extends JFrame {
    private static final String CARD_RECORDS = "records";
    private static final String CARD_PROGRAMME = "programme";
    private static final String CARD_WHAT_IF = "whatIf";
    private static final String CARD_PLANNER = "planner";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentHost = new JPanel(cardLayout);
    private final List<SidebarNavItem> navItems = new ArrayList<>();

    public MainFrame(
            JPanel recordsPanel,
            JPanel programmePanel,
            JPanel whatIfPanel,
            JPanel retakePlannerPanel) {
        super("Academic Studio — Academic Performance Analysis & Retake Planner");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1060, 680));
        setPreferredSize(new Dimension(1260, 790));

        JPanel root = new UiTheme.MeshBackgroundPanel(new BorderLayout(16, 0));
        root.setBorder(new EmptyBorder(16, 16, 16, 18));

        JPanel sidebar = buildSidebar();

        contentHost.setOpaque(false);
        contentHost.add(recordsPanel, CARD_RECORDS);
        contentHost.add(programmePanel, CARD_PROGRAMME);
        contentHost.add(whatIfPanel, CARD_WHAT_IF);
        contentHost.add(retakePlannerPanel, CARD_PLANNER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(contentHost, BorderLayout.CENTER);

        setContentPane(root);
        selectCard(CARD_RECORDS);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = UiTheme.createGlassSidebar(new BorderLayout(0, 18), 16);
        sidebar.setPreferredSize(new Dimension(252, 0));

        // Top brand header with circular Quick Guide button
        JPanel brandBox = new JPanel(new BorderLayout(8, 0));
        brandBox.setOpaque(false);
        brandBox.setBorder(new EmptyBorder(6, 8, 8, 6));

        JLabel appTitle = new JLabel("Academic Studio");
        appTitle.setFont(UiTheme.FONT_APP_TITLE);
        appTitle.setForeground(UiTheme.TEXT_PRIMARY);

        JButton helpBtn = UiTheme.createHelpButton();
        helpBtn.addActionListener(e -> showQuickGuide());

        brandBox.add(appTitle, BorderLayout.WEST);
        brandBox.add(helpBtn, BorderLayout.EAST);

        // Center navigation list
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));

        JLabel navHeading = new JLabel("WORKSPACE");
        navHeading.setFont(UiTheme.FONT_KPI_LABEL);
        navHeading.setForeground(UiTheme.TEXT_MUTED);
        navHeading.setBorder(new EmptyBorder(0, 10, 8, 10));
        navHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        navList.add(navHeading);

        addNavItem(navList, CARD_RECORDS, "Academic Records", "Grades, search & live GPA");
        navList.add(Box.createVerticalStrut(8));
        addNavItem(navList, CARD_PROGRAMME, "Study Programme", "Courses & major flags");
        navList.add(Box.createVerticalStrut(8));
        addNavItem(navList, CARD_WHAT_IF, "What-If Diagnosis", "Target GPA & gap check");
        navList.add(Box.createVerticalStrut(8));
        addNavItem(navList, CARD_PLANNER, "Retake Planner", "Recommendations & history");

        // Bottom embedded DB status pill
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(8, 6, 4, 6));
        UiTheme.PillBadge dbBadge = UiTheme.createPillBadge(
                "●  Apache Derby Embedded", UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG);
        footer.add(dbBadge, BorderLayout.CENTER);

        sidebar.add(brandBox, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavItem(JPanel container, String cardKey, String title, String subtitle) {
        SidebarNavItem item = new SidebarNavItem(cardKey, title, subtitle, () -> selectCard(cardKey));
        navItems.add(item);
        container.add(item);
    }

    private void selectCard(String cardKey) {
        cardLayout.show(contentHost, cardKey);
        for (SidebarNavItem item : navItems) {
            item.setActive(item.cardKey.equals(cardKey));
        }
        contentHost.revalidate();
        contentHost.repaint();
    }

    private void showQuickGuide() {
        String guide = """
                <html><body style='width:390px; font-family:Segoe UI, sans-serif;'>
                <ul style='margin-left:14px;'>
                  <li><b>1. Academic Records:</b> Click <i>Load Sample Data</i> or <i>Import CSV</i> to load grades.
                      Click any table row to auto-fill and edit it in the right-hand inspector, or click
                      <i>New / Clear</i> to add a new course attempt. Overall GPA uses the highest attempt per course.</li>
                  <li><b>2. Study Programme:</b> Import a <code>.xlsx</code> curriculum plan and click checkboxes directly
                      in the <i>Major / Relevant</i> column to update Major GPA live.</li>
                  <li><b>3. What-If Diagnosis:</b> Switch between <i>OVERALL</i> and <i>MAJOR</i> scope, tick target
                      courses, and simulate projected GPA gains.</li>
                  <li><b>4. Retake Planner:</b> Configure target GPA &amp; rules, click <i>Save Rules</i> to persist
                      settings, generate retake recommendations, and save/export plan snapshots.</li>
                </ul>
                <p>All changes are automatically saved to the embedded Apache Derby database.</p>
                </body></html>
                """;
        UiTheme.showInfoDialog(this, "Quick Guide — Academic Studio", guide);
    }

    /**
     * Pill-shaped sidebar navigation item with active electric-blue highlight.
     */
    private static final class SidebarNavItem extends JPanel {
        private final String cardKey;
        private final JLabel titleLabel;
        private final JLabel subtitleLabel;
        private boolean active;
        private boolean hovered;

        SidebarNavItem(String cardKey, String title, String subtitle, Runnable onSelect) {
            this.cardKey = cardKey;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(11, 14, 11, 14));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            titleLabel = new JLabel(title);
            titleLabel.setFont(UiTheme.FONT_BODY_BOLD);
            titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            subtitleLabel = new JLabel(subtitle);
            subtitleLabel.setFont(UiTheme.FONT_CAPTION);
            subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            add(titleLabel);
            add(Box.createVerticalStrut(2));
            add(subtitleLabel);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        onSelect.run();
                    }
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
            setActive(false);
        }

        void setActive(boolean active) {
            this.active = active;
            titleLabel.setForeground(active ? Color.WHITE : UiTheme.TEXT_PRIMARY);
            subtitleLabel.setForeground(
                    active ? new Color(255, 255, 255, 215) : UiTheme.TEXT_SECONDARY);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(UiTheme.ACCENT_BLUE);
                g2.fill(new RoundRectangle2D.Double(
                        0, 0, getWidth(), getHeight(), UiTheme.PILL_RADIUS * 2, UiTheme.PILL_RADIUS * 2));
            } else if (hovered) {
                g2.setColor(new Color(0, 113, 227, 18));
                g2.fill(new RoundRectangle2D.Double(
                        0, 0, getWidth(), getHeight(), UiTheme.PILL_RADIUS * 2, UiTheme.PILL_RADIUS * 2));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
