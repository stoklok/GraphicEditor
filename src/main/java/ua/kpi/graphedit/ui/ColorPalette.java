package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.service.DrawingService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class ColorPalette extends JPanel {
    private static final int[] COLORS = {
            0x000000, 0x404040, 0x808080, 0xFFFFFF,
            0xC83C3C, 0xE67E22, 0xF1C40F, 0x2E8B57,
            0x1ABC9C, 0x3C78C8, 0x1F3A93, 0x8E44AD,
            0xE84393, 0x8B5A2B, 0xFFB6C1, 0xB5E61D,
            0x7FDBFF, 0xADD8E6, 0xD2B48C, 0xC0C0C0,
    };

    private final DrawingService drawing;
    private final Swatch current = new Swatch(0x000000);
    private final Swatch fillSwatch = new Swatch(0xFFFFFF);
    private final JLabel hex = new JLabel();
    private boolean fillTarget;

    public ColorPalette(DrawingService drawing) {
        this.drawing = drawing;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel top = new JPanel(new BorderLayout(0, 4));
        JPanel targets = new JPanel(new GridLayout(1, 2, 6, 0));
        targets.add(target("Контур", current, false));
        targets.add(target("Заливка", fillSwatch, true));
        top.add(targets, BorderLayout.CENTER);
        top.add(hex, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, 4, 3, 3));
        for (int rgb : COLORS) {
            Swatch swatch = new Swatch(rgb);
            swatch.setPreferredSize(new Dimension(28, 28));
            swatch.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { pick(rgb); }
            });
            grid.add(swatch);
        }
        add(grid, BorderLayout.CENTER);

        JButton other = new JButton("Інший колір…");
        other.addActionListener(e -> {
            Color chosen = JColorChooser.showDialog(this, "Колір", new Color(fillTarget ? fillSwatch.rgb : current.rgb));
            if (chosen != null) {
                pick(chosen.getRGB() & 0xFFFFFF);
            }
        });
        add(other, BorderLayout.SOUTH);

        current.setRgb(drawing.style().color() & 0xFFFFFF);
        fillSwatch.setRgb(drawing.style().fillColor() & 0xFFFFFF);
        selectTarget(false);
        setPreferredSize(new Dimension(150, getPreferredSize().height));
    }

    private JPanel target(String title, Swatch swatch, boolean isFill) {
        JPanel panel = new JPanel(new BorderLayout(0, 2));
        JLabel label = new JLabel(title, JLabel.CENTER);
        label.setFont(label.getFont().deriveFont(11f));
        swatch.setPreferredSize(new Dimension(40, 30));
        panel.add(swatch, BorderLayout.CENTER);
        panel.add(label, BorderLayout.SOUTH);
        MouseAdapter select = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { selectTarget(isFill); }
        };
        swatch.addMouseListener(select);
        label.addMouseListener(select);
        return panel;
    }

    private void selectTarget(boolean isFill) {
        fillTarget = isFill;
        current.setSelected(!isFill);
        fillSwatch.setSelected(isFill);
        hex.setText(String.format("%s #%06X", isFill ? "Заливка" : "Контур", isFill ? fillSwatch.rgb : current.rgb));
    }

    public void pick(int rgb) {
        if (fillTarget) {
            drawing.setFillColor(0xFF000000 | rgb);
            fillSwatch.setRgb(rgb);
        } else {
            drawing.setColor(0xFF000000 | rgb);
            current.setRgb(rgb);
        }
        selectTarget(fillTarget);
    }

    public void pickArgb(int argb) {
        if ((argb >>> 24) != 0) {
            pick(argb & 0xFFFFFF);
        }
    }

    public int currentRgb() { return current.rgb; }

    public int fillRgb() { return fillSwatch.rgb; }

    private static final class Swatch extends JComponent {
        private int rgb;
        private boolean selected;

        void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        Swatch(int rgb) {
            this.rgb = rgb;
        }

        void setRgb(int rgb) {
            this.rgb = rgb;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            g.setColor(new Color(rgb));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(selected ? new Color(0x2D7FF9) : Color.DARK_GRAY);
            g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            if (selected) {
                g.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
            }
        }
    }
}
