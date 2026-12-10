package ua.kpi.graphedit.ui;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public final class EffectPreviewDialog {
    private EffectPreviewDialog() { }

    public static boolean confirm(Component parent, String effectName, BufferedImage before, BufferedImage after) {
        JPanel panel = new JPanel(new GridLayout(1, 2, 12, 0));
        panel.add(side("До", before));
        panel.add(side("Після", after));
        Object[] options = {"Застосувати", "Скасувати"};
        int answer = JOptionPane.showOptionDialog(parent, panel, "Ефект: " + effectName,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        return answer == 0;
    }

    private static JPanel side(String title, BufferedImage image) {
        JPanel p = new JPanel(new java.awt.BorderLayout(0, 4));
        JLabel label = new JLabel(new ImageIcon(onCheckerboard(image)));
        label.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        p.add(new JLabel(title, JLabel.CENTER), java.awt.BorderLayout.NORTH);
        p.add(label, java.awt.BorderLayout.CENTER);
        return p;
    }

    static BufferedImage onCheckerboard(BufferedImage image) {
        BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        for (int y = 0; y < out.getHeight(); y += 8) {
            for (int x = 0; x < out.getWidth(); x += 8) {
                g.setColor(((x / 8 + y / 8) % 2 == 0) ? Color.WHITE : new Color(0xCCCCCC));
                g.fillRect(x, y, 8, 8);
            }
        }
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return out;
    }
}
