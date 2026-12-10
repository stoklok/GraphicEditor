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
    private final JLabel hex = new JLabel();

    public ColorPalette(DrawingService drawing) {
        this.drawing = drawing;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel top = new JPanel(new BorderLayout(6, 0));
        current.setPreferredSize(new Dimension(34, 34));
        top.add(current, BorderLayout.WEST);
        top.add(hex, BorderLayout.CENTER);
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
            Color chosen = JColorChooser.showDialog(this, "Колір", new Color(current.rgb));
            if (chosen != null) {
                pick(chosen.getRGB() & 0xFFFFFF);
            }
        });
        add(other, BorderLayout.SOUTH);

        pick(drawing.style().color() & 0xFFFFFF);
        setPreferredSize(new Dimension(150, getPreferredSize().height));
    }

    public void pick(int rgb) {
        drawing.setColor(0xFF000000 | rgb);
        current.setRgb(rgb);
        hex.setText(String.format("#%06X", rgb));
    }

    public int currentRgb() { return current.rgb; }

    private static final class Swatch extends JComponent {
        private int rgb;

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
            g.setColor(Color.DARK_GRAY);
            g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
        }
    }
}
