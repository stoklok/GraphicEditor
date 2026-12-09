package ua.kpi.graphedit.format;

import java.awt.image.BufferedImage;

public interface IImageFormat {
    String name();
    byte[] encode(BufferedImage image);
}
