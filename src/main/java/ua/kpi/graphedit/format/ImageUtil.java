package ua.kpi.graphedit.format;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

final class ImageUtil {
    private ImageUtil() { }

    static BufferedImage flatten(BufferedImage src, int background) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(background));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }
}
