package ua.kpi.graphedit.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Optional;

public class NewProjectDialog extends JPanel {

    public record Result(String name, int width, int height, String background) { }

    private static final String CUSTOM = "Свій розмір";
    private static final String[] PRESET_LABELS = {"800 × 600", "1024 × 768", "1280 × 720", "1920 × 1080", CUSTOM};
    private static final int[][] PRESET_SIZES = {{800, 600}, {1024, 768}, {1280, 720}, {1920, 1080}};

    private final JTextField name = new JTextField(18);
    private final JComboBox<String> presets = new JComboBox<>(PRESET_LABELS);
    private final JSpinner width = new JSpinner(new SpinnerNumberModel(800, 1, 8000, 10));
    private final JSpinner height = new JSpinner(new SpinnerNumberModel(600, 1, 8000, 10));
    private final JButton colorButton = new JButton();
    private int background = 0xFFFFFF;

    public NewProjectDialog(String defaultName) {
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        name.setText(defaultName);
        width.setEditor(new JSpinner.NumberEditor(width, "#"));
        height.setEditor(new JSpinner.NumberEditor(height, "#"));

        row(0, "Назва:", name);
        row(1, "Розмір:", presets);
        row(2, "Ширина, пкс:", width);
        row(3, "Висота, пкс:", height);
        row(4, "Колір тла:", colorButton);

        presets.addActionListener(e -> applyPreset(presets.getSelectedIndex()));
        colorButton.addActionListener(e -> {
            Color chosen = JColorChooser.showDialog(this, "Колір тла", new Color(background));
            if (chosen != null) {
                setBackgroundColor(chosen.getRGB() & 0xFFFFFF);
            }
        });
        colorButton.setPreferredSize(new Dimension(120, 26));
        setBackgroundColor(0xFFFFFF);
    }

    public void applyPreset(int index) {
        if (index >= 0 && index < PRESET_SIZES.length) {
            width.setValue(PRESET_SIZES[index][0]);
            height.setValue(PRESET_SIZES[index][1]);
        }
    }

    public void setBackgroundColor(int rgb) {
        this.background = rgb & 0xFFFFFF;
        colorButton.setText(String.format("#%06X", this.background));
        colorButton.setIcon(new SwatchIcon(new Color(this.background)));
    }

    public void setProjectName(String text) { name.setText(text); }

    public void setCanvasSize(int w, int h) {
        width.setValue(w);
        height.setValue(h);
    }

    public String validationError() {
        if (name.getText().isBlank()) {
            return "Назва проєкту не може бути порожньою";
        }
        return null;
    }

    public Result result() {
        return new Result(name.getText().trim(), (Integer) width.getValue(), (Integer) height.getValue(),
                String.format("#%06X", background));
    }

    public static Optional<Result> ask(Component parent, String defaultName) {
        NewProjectDialog form = new NewProjectDialog(defaultName);
        while (true) {
            int answer = JOptionPane.showConfirmDialog(parent, form, "Новий проєкт",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return Optional.empty();
            }
            String error = form.validationError();
            if (error == null) {
                return Optional.of(form.result());
            }
            JOptionPane.showMessageDialog(parent, error, "Новий проєкт", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void row(int y, String label, Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.insets = new Insets(3, 3, 3, 3);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        add(field, c);
    }

    private record SwatchIcon(Color color) implements javax.swing.Icon {
        @Override public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
            g.setColor(color);
            g.fillRect(x, y, getIconWidth(), getIconHeight());
            g.setColor(Color.DARK_GRAY);
            g.drawRect(x, y, getIconWidth() - 1, getIconHeight() - 1);
        }

        @Override public int getIconWidth() { return 16; }

        @Override public int getIconHeight() { return 16; }
    }
}
