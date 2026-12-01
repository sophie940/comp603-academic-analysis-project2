package edu.academic.analysis.ui;

import java.awt.Component;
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

    static JButton button(String title, JLabel status, Action action) {
        JButton button = new JButton(title);
        button.addActionListener(event -> {
            try {
                action.run();
            } catch (SQLException | IOException | IllegalArgumentException | IllegalStateException ex) {
                String message = errorMessage(ex);
                status.setText(message);
                if (!GraphicsEnvironment.isHeadless()) {
                    JOptionPane.showMessageDialog(button, message, title, JOptionPane.ERROR_MESSAGE);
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
        JLabel caption = new JLabel(label);
        caption.setLabelFor(input);
        panel.add(caption);
        panel.add(input);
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
}
