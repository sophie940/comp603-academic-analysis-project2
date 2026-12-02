package edu.academic.analysis.ui;

import edu.academic.analysis.GpaScope;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.LayoutManager;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;
import java.util.OptionalDouble;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

final class PanelControls {
    private PanelControls() {}

    interface Action {
        void run() throws SQLException, IOException;
    }

    static JButton wireAction(JButton button, JLabel status, Action action) {
        button.addActionListener(event -> {
            try {
                action.run();
            } catch (SQLException | IOException | IllegalArgumentException | IllegalStateException ex) {
                String message = errorMessage(ex);
                status.setText(message);
                if (!GraphicsEnvironment.isHeadless()) {
                    JOptionPane.showMessageDialog(button, message, button.getText(), JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        return button;
    }

    static String errorMessage(Exception ex) {
        if (ex instanceof SQLException) return "Could not access academic data. Check the database and retry.";
        if (ex instanceof IOException) return "Could not write the report. Choose a writable location.";
        return ex.getMessage();
    }

    static DefaultTableModel table(String... headers) {
        return new DefaultTableModel(headers, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    static void field(JPanel panel, String label, Component input) {
        JLabel caption = UiTheme.createFieldLabel(label);
        caption.setLabelFor(input);
        panel.add(caption);
        panel.add(input);
    }

    static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static JLabel caption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_CAPTION);
        label.setForeground(UiTheme.TEXT_SECONDARY);
        return label;
    }

    static JComboBox<GpaScope> scopeBox() {
        JComboBox<GpaScope> combo = new JComboBox<>(GpaScope.values());
        combo.setFont(UiTheme.FONT_BODY);
        combo.setForeground(UiTheme.TEXT_PRIMARY);
        combo.setBackground(Color.WHITE);
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width,
                UiTheme.createTextField(1).getPreferredSize().height));
        return combo;
    }

    static void widths(JTable table, int... widths) {
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    static double number(JTextField field, String name, double maximum) {
        try {
            double value = Double.parseDouble(field.getText().trim());
            if (Double.isFinite(value) && value >= 0 && value <= maximum) return value;
        } catch (NumberFormatException ignored) {
            // Use the same field-specific guidance for malformed and out-of-range values.
        }
        throw new IllegalArgumentException(name + " must be a number between 0 and " + maximum + ".");
    }

    static String display(OptionalDouble value) {
        return value.isPresent() ? String.format(Locale.ROOT, "%.3f", value.getAsDouble()) : "—";
    }

    static String display(Double value) {
        return value == null ? "—" : String.format(Locale.ROOT, "%.3f", value);
    }

    static String displaySigned(OptionalDouble value) {
        if (value.isEmpty()) return "—";
        double gain = value.getAsDouble();
        if (gain == 0) return "0.000";
        return gain > 0 ? "+" + display(value) : display(value);
    }
}
