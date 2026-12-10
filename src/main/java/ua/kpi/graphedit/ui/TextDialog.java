package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.model.TextSpec;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Optional;

public class TextDialog extends JPanel {
    private static final String[] FONTS = {"SansSerif", "Serif", "Monospaced", "Arial", "Times New Roman", "Verdana"};

    private final JTextArea text = new JTextArea(4, 24);
    private final JComboBox<String> font = new JComboBox<>(FONTS);
    private final JSpinner size = new JSpinner(new SpinnerNumberModel(24, 1, 1000, 2));
    private final JCheckBox bold = new JCheckBox("Напівжирний");
    private final JCheckBox italic = new JCheckBox("Курсив");
    private final JSpinner x = new JSpinner(new SpinnerNumberModel(0, -8000, 8000, 1));
    private final JSpinner y = new JSpinner(new SpinnerNumberModel(0, -8000, 8000, 1));
    private final JButton colorButton = new JButton("Колір…");
    private int color;

    public TextDialog(TextSpec initial) {
        setLayout(new GridBagLayout());
        text.setText(initial.text());
        font.setSelectedItem(initial.fontName());
        font.setEditable(true);
        size.setValue(initial.size());
        bold.setSelected(initial.bold());
        italic.setSelected(initial.italic());
        x.setValue(initial.x());
        y.setValue(initial.y());
        setColor(initial.color());
        colorButton.addActionListener(e -> {
            Color chosen = JColorChooser.showDialog(this, "Колір тексту", new Color(color, true));
            if (chosen != null) {
                setColor(0xFF000000 | (chosen.getRGB() & 0xFFFFFF));
            }
        });

        row(0, new JLabel("Текст:"), new JScrollPane(text));
        row(1, new JLabel("Шрифт:"), font);
        row(2, new JLabel("Розмір:"), size);
        JPanel style = new JPanel();
        style.add(bold);
        style.add(italic);
        row(3, new JLabel("Стиль:"), style);
        row(4, new JLabel("Колір:"), colorButton);
        JPanel pos = new JPanel();
        pos.add(new JLabel("X"));
        pos.add(x);
        pos.add(new JLabel("Y"));
        pos.add(y);
        row(5, new JLabel("Положення:"), pos);
        setPreferredSize(new Dimension(380, getPreferredSize().height));
    }

    private void row(int index, JLabel label, Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = index;
        c.insets = new Insets(3, 3, 3, 3);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        add(field, c);
    }

    private void setColor(int argb) {
        this.color = argb;
        colorButton.setBackground(new Color(argb, true));
        colorButton.setForeground(luminance(argb) > 140 ? Color.BLACK : Color.WHITE);
        colorButton.setText(String.format("#%06X", argb & 0xFFFFFF));
    }

    private static int luminance(int argb) {
        return (((argb >> 16) & 0xFF) * 299 + ((argb >> 8) & 0xFF) * 587 + (argb & 0xFF) * 114) / 1000;
    }

    TextSpec spec() {
        String value = text.getText();
        if (value.isBlank()) {
            throw new IllegalArgumentException("Текст не може бути порожнім");
        }
        return new TextSpec(value, String.valueOf(font.getSelectedItem()), (Integer) size.getValue(),
                bold.isSelected(), italic.isSelected(), color, (Integer) x.getValue(), (Integer) y.getValue());
    }

    public static Optional<TextSpec> ask(Component parent, String title, TextSpec initial) {
        TextDialog dialog = new TextDialog(initial);
        dialog.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        int answer = JOptionPane.showConfirmDialog(parent, dialog, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION || dialog.text.getText().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(dialog.spec());
    }
}
