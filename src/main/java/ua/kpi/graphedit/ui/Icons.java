package ua.kpi.graphedit.ui;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.Image;
import java.awt.image.BaseMultiResolutionImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class Icons {
    private static final Set<String> TOOLS = Set.of("pencil", "eraser", "line", "rect", "ellipse", "text", "fill", "pipette");
    private static final int[] APP_SIZES = {16, 32, 64};

    private Icons() { }

    public static Icon tool(String tool) {
        if (!TOOLS.contains(tool)) {
            throw new IllegalArgumentException("Немає іконки для інструмента: " + tool);
        }
        Image normal = read("/icons/" + tool + ".png");
        Image large = read("/icons/" + tool + "@2x.png");
        return new ImageIcon(new BaseMultiResolutionImage(normal, large));
    }

    public static List<Image> appIcons() {
        List<Image> images = new ArrayList<>();
        for (int size : APP_SIZES) {
            images.add(read("/icons/app-" + size + ".png"));
        }
        return images;
    }

    private static Image read(String resource) {
        try (InputStream in = Icons.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Не знайдено ресурс " + resource);
            }
            return ImageIO.read(in);
        } catch (IOException e) {
            throw new IllegalStateException("Не вдалося прочитати " + resource, e);
        }
    }
}
