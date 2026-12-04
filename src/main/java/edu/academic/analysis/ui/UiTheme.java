package edu.academic.analysis.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Shared Apple-inspired 2026 visual design system for all four Swing views.
 *
 * <p>Combines minimalism, subtle aurora mesh-gradient backgrounds, frosted
 * glassmorphism surfaces, and large 24px rounded cards with soft ambient
 * shadows using pure Java2D (zero external UI dependencies).
 */
public final class UiTheme {

    // Palette: Neutral minimalism + vibrant electric blue accent
    public static final Color CANVAS_BASE = new Color(244, 246, 251);
    public static final Color ACCENT_BLUE = new Color(0, 113, 227);
    public static final Color ACCENT_BLUE_HOVER = new Color(10, 132, 255);
    public static final Color ACCENT_BLUE_PRESSED = new Color(0, 91, 191);
    public static final Color ACCENT_BLUE_SOFT = new Color(0, 113, 227, 26);

    public static final Color TEXT_PRIMARY = new Color(29, 29, 31);
    public static final Color TEXT_SECONDARY = new Color(110, 110, 115);
    public static final Color TEXT_MUTED = new Color(142, 142, 147);

    public static final Color SUCCESS_FG = new Color(27, 135, 63);
    public static final Color SUCCESS_BG = new Color(52, 199, 89, 34);
    public static final Color DANGER_FG = new Color(215, 0, 21);
    public static final Color DANGER_BG = new Color(255, 59, 48, 28);
    public static final Color DANGER_BG_HOVER = new Color(255, 59, 48, 48);
    public static final Color WARNING_FG = new Color(178, 94, 0);
    public static final Color WARNING_BG = new Color(255, 159, 10, 34);

    public static final Color DIVIDER = new Color(230, 234, 242);
    public static final Color TABLE_HEADER_BG = new Color(248, 250, 253);
    public static final Color TABLE_SELECTION_BG = new Color(224, 240, 255);
    public static final Color GLASS_SIDEBAR_FILL = new Color(255, 255, 255, 198);
    public static final Color GLASS_CARD_FILL = new Color(255, 255, 255, 216);
    public static final Color CONTENT_CARD_FILL = new Color(255, 255, 255, 238);

    public static final int CARD_RADIUS = 24;
    public static final int CONTROL_RADIUS = 14;
    public static final int PILL_RADIUS = 18;

    private static final String UI_FONT_FAMILY = resolveFontFamily(
            "SF Pro Display", "Segoe UI", "Microsoft YaHei UI", Font.SANS_SERIF);
    private static final String DATA_FONT_FAMILY = resolveFontFamily(
            "PingFang SC", "Microsoft YaHei UI", "Segoe UI", Font.SANS_SERIF);

    public static final Font FONT_APP_TITLE = new Font(UI_FONT_FAMILY, Font.BOLD, 18);
    public static final Font FONT_PAGE_TITLE = new Font(UI_FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_SECTION_TITLE = new Font(UI_FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_KPI_VALUE = new Font(UI_FONT_FAMILY, Font.BOLD, 28);
    public static final Font FONT_KPI_LABEL = new Font(UI_FONT_FAMILY, Font.BOLD, 11);
    public static final Font FONT_BODY = new Font(DATA_FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(UI_FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_BUTTON = new Font(UI_FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_CAPTION = new Font(UI_FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(UI_FONT_FAMILY, Font.BOLD, 11);

    private UiTheme() {
    }

    private static String resolveFontFamily(String... preferred) {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String name : preferred) {
            if (available.contains(name)) {
                return name;
            }
        }
        return Font.SANS_SERIF;
    }

    /**
     * Creates a frosted glassmorphism card (24px rounded corners, translucent fill,
     * specular top highlight, and soft ambient drop shadow).
     */
    public static JPanel createGlassCard(LayoutManager layout, int padding) {
        return new GlassCardPanel(layout, GLASS_CARD_FILL, CARD_RADIUS, padding);
    }

    /**
     * Creates a higher-opacity frosted content card ideal for data tables and forms.
     */
    public static JPanel createContentCard(LayoutManager layout, int padding) {
        return new GlassCardPanel(layout, CONTENT_CARD_FILL, CARD_RADIUS, padding);
    }

    /**
     * Creates a floating frosted glass container used for the navigation sidebar.
     */
    public static JPanel createGlassSidebar(LayoutManager layout, int padding) {
        return new GlassCardPanel(layout, GLASS_SIDEBAR_FILL, CARD_RADIUS, padding);
    }

    /**
     * Creates a consistent top page header shared across all four workspace views.
     */
    public static JPanel createPageHeader(String title, String subtitle, JComponent trailingActions) {
        JPanel header = new JPanel(new BorderLayout(16, 4));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(4, 4, 8, 4));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(FONT_PAGE_TITLE);
        titleLabel.setForeground(TEXT_PRIMARY);

        header.add(titleLabel, BorderLayout.WEST);
        if (trailingActions != null) {
            trailingActions.setOpaque(false);
            header.add(trailingActions, BorderLayout.EAST);
        }
        return header;
    }

    /**
     * Creates a frosted-glass KPI metric card with a large numeric readout.
     */
    public static JPanel createKpiCard(String title, JLabel valueLabel, String caption) {
        JPanel card = createGlassCard(new BorderLayout(0, 8), 16);

        JLabel titleLbl = new JLabel(title.toUpperCase());
        titleLbl.setFont(FONT_KPI_LABEL);
        titleLbl.setForeground(TEXT_SECONDARY);

        valueLabel.setFont(FONT_KPI_VALUE);
        valueLabel.setForeground(TEXT_PRIMARY);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    public static JButton createPrimaryButton(String text) {
        return new RoundedButton(
                text,
                ACCENT_BLUE,
                ACCENT_BLUE_HOVER,
                ACCENT_BLUE_PRESSED,
                Color.WHITE,
                null,
                FONT_BODY_BOLD);
    }

    public static JButton createSecondaryButton(String text) {
        return new RoundedButton(
                text,
                new Color(255, 255, 255, 225),
                new Color(242, 245, 252, 248),
                new Color(230, 235, 246, 252),
                TEXT_PRIMARY,
                new Color(15, 23, 42, 24),
                FONT_BUTTON);
    }

    public static JButton createDangerButton(String text) {
        return new RoundedButton(
                text,
                DANGER_BG,
                DANGER_BG_HOVER,
                new Color(255, 59, 48, 70),
                DANGER_FG,
                new Color(215, 0, 21, 35),
                FONT_BODY_BOLD);
    }

    /**
     * Creates a compact circular '?' help button for opening a Quick Guide dialog.
     */
    public static JButton createHelpButton() {
        JButton btn = new RoundedButton(
                "?",
                new Color(0, 113, 227, 22),
                new Color(0, 113, 227, 44),
                new Color(0, 113, 227, 68),
                ACCENT_BLUE,
                new Color(0, 113, 227, 50),
                FONT_BODY_BOLD);
        Dimension size = new Dimension(28, 28);
        btn.setPreferredSize(size);
        btn.setMinimumSize(size);
        btn.setMaximumSize(size);
        btn.setBorder(new EmptyBorder(0, 0, 0, 0));
        btn.setToolTipText("Quick Guide");
        return btn;
    }

    public static JTextField createTextField(int columns) {
        JTextField field = new JTextField(columns) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fill(new RoundRectangle2D.Double(
                        1, 1, getWidth() - 2, getHeight() - 2, CONTROL_RADIUS, CONTROL_RADIUS));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        field.setOpaque(false);
        field.setBackground(new Color(255, 255, 255, 245));
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(ACCENT_BLUE);
        field.setFont(FONT_BODY);
        RoundedFieldBorder border = new RoundedFieldBorder(false);
        field.setBorder(border);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                border.setFocused(true);
                field.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                border.setFocused(false);
                field.repaint();
            }
        });
        return field;
    }

    public static JCheckBox createCheckBox(String text) {
        JCheckBox box = new JCheckBox(text);
        box.setOpaque(false);
        box.setFont(FONT_BODY);
        box.setForeground(TEXT_PRIMARY);
        box.setFocusPainted(false);
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return box;
    }

    public static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SMALL_BOLD);
        label.setForeground(TEXT_SECONDARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    public static PillBadge createPillBadge(String text, Color background, Color foreground) {
        return new PillBadge(text, background, foreground);
    }

    /**
     * Applies consistent spacing, typography, header styling, and selection tint to a JTable.
     */
    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(Color.WHITE);
        table.setRowHeight(36);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(DIVIDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(TABLE_SELECTION_BG);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, false, false, row, col);
                lbl.setFont(FONT_SMALL_BOLD);
                lbl.setForeground(TEXT_SECONDARY);
                lbl.setBackground(TABLE_HEADER_BG);
                lbl.setOpaque(true);
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, DIVIDER),
                        new EmptyBorder(0, 12, 0, 12)));
                return lbl;
            }
        });

        DefaultTableCellRenderer paddedCell = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, false, row, col);
                lbl.setFont(FONT_BODY);
                lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
                if (!isSelected) {
                    lbl.setBackground(row % 2 == 0 ? Color.WHITE : new Color(250, 251, 254));
                    lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        };
        table.setDefaultRenderer(Object.class, paddedCell);
        table.setDefaultRenderer(Integer.class, paddedCell);
        table.setDefaultRenderer(Double.class, paddedCell);
    }

    /**
     * Wraps a styled JTable in a clean borderless scroll pane that blends into cards.
     */
    public static JScrollPane wrapTable(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(DIVIDER, 1));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setOpaque(false);
        return scroll;
    }

    public static void showInfoDialog(Component parent, String title, String message) {
        showModalDialog(parent, title, message, false, false);
    }

    public static void showErrorDialog(Component parent, String title, String message) {
        showModalDialog(parent, title, message, true, false);
    }

    public static boolean showConfirmDialog(
            Component parent, String title, String message, String confirmText) {
        return showModalDialog(parent, title, message, false, true, confirmText);
    }

    private static boolean showModalDialog(
            Component parent, String title, String message, boolean isError, boolean isConfirm) {
        return showModalDialog(parent, title, message, isError, isConfirm, "Confirm");
    }

    private static boolean showModalDialog(
            Component parent,
            String title,
            String message,
            boolean isError,
            boolean isConfirm,
            String confirmText) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        try {
            dialog.setBackground(new Color(0, 0, 0, 0));
        } catch (UnsupportedOperationException ignored) {
            // Fall back to opaque window on platforms without per-pixel translucency.
        }

        final boolean[] confirmed = {false};
        JPanel card = new GlassCardPanel(new BorderLayout(0, 14), Color.WHITE, CARD_RADIUS, 20);

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(FONT_SECTION_TITLE);
        titleLbl.setForeground(isError ? DANGER_FG : TEXT_PRIMARY);
        header.add(titleLbl, BorderLayout.WEST);

        String bodyText = message != null && message.trim().startsWith("<html")
                ? message
                : "<html><body style='width:340px;'>"
                        + escapeHtml(message == null ? "" : message)
                        + "</body></html>";
        JLabel bodyLbl = new JLabel(bodyText);
        bodyLbl.setFont(FONT_BODY);
        bodyLbl.setForeground(TEXT_SECONDARY);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        if (isConfirm) {
            JButton cancelBtn = createSecondaryButton("Cancel");
            JButton okBtn = createDangerButton(confirmText);
            cancelBtn.addActionListener(e -> {
                confirmed[0] = false;
                dialog.dispose();
            });
            okBtn.addActionListener(e -> {
                confirmed[0] = true;
                dialog.dispose();
            });
            footer.add(cancelBtn);
            footer.add(okBtn);
        } else {
            JButton okBtn = createPrimaryButton("OK");
            okBtn.addActionListener(e -> dialog.dispose());
            footer.add(okBtn);
        }

        card.add(header, BorderLayout.NORTH);
        card.add(bodyLbl, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setContentPane(card);
        dialog.pack();
        dialog.setLocationRelativeTo(owner != null ? owner : parent);
        dialog.setVisible(true);
        return confirmed[0];
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    /**
     * Background canvas rendering a soft 2026 Apple/OpenAI-style aurora mesh gradient.
     */
    public static final class MeshBackgroundPanel extends JPanel {
        public MeshBackgroundPanel(LayoutManager layout) {
            super(layout);
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g2.setColor(CANVAS_BASE);
            g2.fillRect(0, 0, w, h);

            float maxDim = Math.max(w, h);
            if (maxDim > 0) {
                paintBlob(g2, w * 0.14f, h * 0.16f, maxDim * 0.55f,
                        new Color(10, 132, 255, 38), new Color(10, 132, 255, 0), w, h);
                paintBlob(g2, w * 0.86f, h * 0.14f, maxDim * 0.52f,
                        new Color(138, 92, 246, 32), new Color(138, 92, 246, 0), w, h);
                paintBlob(g2, w * 0.62f, h * 0.90f, maxDim * 0.56f,
                        new Color(56, 189, 248, 30), new Color(56, 189, 248, 0), w, h);
            }
            g2.dispose();
        }

        private static void paintBlob(
                Graphics2D g2, float cx, float cy, float radius,
                Color inner, Color outer, int w, int h) {
            RadialGradientPaint paint = new RadialGradientPaint(
                    new Point2D.Float(cx, cy),
                    radius,
                    new float[]{0.0f, 1.0f},
                    new Color[]{inner, outer},
                    MultipleGradientPaint.CycleMethod.NO_CYCLE);
            g2.setPaint(paint);
            g2.fillRect(0, 0, w, h);
        }
    }

    /**
     * Frosted glassmorphic card with 24px corners, specular highlight, and soft shadow.
     */
    private static final class GlassCardPanel extends JPanel {
        private static final int SHADOW_SIZE = 6;
        private final Color fillColor;
        private final int radius;

        GlassCardPanel(LayoutManager layout, Color fillColor, int radius, int padding) {
            super(layout);
            this.fillColor = fillColor;
            this.radius = radius;
            setOpaque(false);
            setBorder(new EmptyBorder(
                    padding + 2,
                    padding + SHADOW_SIZE,
                    padding + SHADOW_SIZE,
                    padding + SHADOW_SIZE));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
            g2.setRenderingHint(
                    RenderingHints.KEY_FRACTIONALMETRICS,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);

            int x = SHADOW_SIZE;
            int y = 2;
            int w = getWidth() - SHADOW_SIZE * 2;
            int h = getHeight() - SHADOW_SIZE - 2;
            int arc = radius * 2;

            if (w > 0 && h > 0) {
                // Soft multi-layer ambient shadow
                for (int i = SHADOW_SIZE; i >= 1; i--) {
                    int alpha = Math.max(2, 11 - i * 2);
                    g2.setColor(new Color(15, 23, 42, alpha));
                    g2.fill(new RoundRectangle2D.Double(
                            x - i * 0.35, y + i * 0.85, w + i * 0.7, h + i * 0.35, arc, arc));
                }

                // Translucent frosted glass surface
                RoundRectangle2D cardShape = new RoundRectangle2D.Double(x, y, w, h, arc, arc);
                g2.setColor(fillColor);
                g2.fill(cardShape);

                // Subtle white inner specular highlight (Glassmorphism edge)
                g2.setStroke(new BasicStroke(1.2f));
                g2.setColor(new Color(255, 255, 255, 235));
                g2.draw(new RoundRectangle2D.Double(x + 1, y + 1, w - 2, h - 2, arc - 2, arc - 2));

                // Ultra-soft outer hairline
                g2.setStroke(new BasicStroke(1.0f));
                g2.setColor(new Color(15, 23, 42, 16));
                g2.draw(cardShape);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Rounded interactive button with smooth hover and press feedback.
     */
    private static final class RoundedButton extends JButton {
        private final Color baseBg;
        private final Color hoverBg;
        private final Color pressedBg;
        private final Color borderColor;
        private boolean hovered;
        private boolean pressed;

        RoundedButton(
                String text,
                Color baseBg,
                Color hoverBg,
                Color pressedBg,
                Color fg,
                Color borderColor,
                Font font) {
            super(text);
            this.baseBg = baseBg;
            this.hoverBg = hoverBg;
            this.pressedBg = pressedBg;
            this.borderColor = borderColor;

            setFont(font);
            setForeground(fg);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 16, 9, 16));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    pressed = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
            g2.setRenderingHint(
                    RenderingHints.KEY_FRACTIONALMETRICS,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);

            Color fill = pressed ? pressedBg : (hovered ? hoverBg : baseBg);
            if (!isEnabled()) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
            }
            double arc = getWidth() == getHeight() ? getWidth() - 1 : CONTROL_RADIUS;
            RoundRectangle2D shape = new RoundRectangle2D.Double(
                    0.5, 0.5, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(fill);
            g2.fill(shape);

            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(shape);
            }

            g2.setFont(getFont());
            g2.setColor(getForeground());
            FontMetrics fm = g2.getFontMetrics();
            int textX = (getWidth() - fm.stringWidth(getText())) / 2;
            int textY = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), textX, textY);
            g2.dispose();
        }
    }

    /**
     * Rounded border for JTextField with electric blue focus highlight.
     */
    private static final class RoundedFieldBorder extends AbstractBorder {
        private boolean focused;

        RoundedFieldBorder(boolean focused) {
            this.focused = focused;
        }

        void setFocused(boolean focused) {
            this.focused = focused;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setStroke(new BasicStroke(focused ? 1.8f : 1.0f));
            g2.setColor(focused ? ACCENT_BLUE : new Color(15, 23, 42, 32));
            g2.draw(new RoundRectangle2D.Double(
                    x + 1, y + 1, width - 2, height - 2, CONTROL_RADIUS, CONTROL_RADIUS));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(8, 12, 8, 12);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(8, 12, 8, 12);
            return insets;
        }
    }

    /**
     * Compact pill badge for status cues (e.g., Add/Edit mode, Pass/Fail, DB status).
     */
    public static final class PillBadge extends JLabel {
        private Color pillBg;

        public PillBadge(String text, Color pillBg, Color pillFg) {
            super(text, SwingConstants.CENTER);
            this.pillBg = pillBg;
            setForeground(pillFg);
            setFont(FONT_SMALL_BOLD);
            setOpaque(false);
            setBorder(new EmptyBorder(4, 11, 4, 11));
        }

        public void updateBadge(String text, Color bg, Color fg) {
            setText(text);
            this.pillBg = bg;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
            g2.setRenderingHint(
                    RenderingHints.KEY_FRACTIONALMETRICS,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g2.setColor(pillBg);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
