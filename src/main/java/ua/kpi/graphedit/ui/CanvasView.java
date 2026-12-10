package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.model.TextLayer;
import ua.kpi.graphedit.model.TextSpec;
import ua.kpi.graphedit.service.DrawingService;
import ua.kpi.graphedit.service.LayerService;
import ua.kpi.graphedit.service.ProjectService;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.style.DrawStyle;

import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.TexturePaint;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class CanvasView extends JComponent {
    private static final int MARGIN = 24;
    private static final double MIN_ZOOM = 0.1;
    private static final double MAX_ZOOM = 32;

    private final ProjectService projects;
    private final LayerService layers;
    private final DrawingService drawing;
    private final EventBus bus;

    private BufferedImage composite;
    private boolean dirty = true;
    private double zoom = 1.0;
    private String tool = DrawingService.PENCIL;
    private int fontSize = 24;

    private final List<Point> stroke = new ArrayList<>();
    private Point dragStart;
    private Point dragCurrent;

    private Runnable viewListener = () -> { };
    private Consumer<Point> hoverListener = p -> { };
    private java.util.function.IntConsumer pickListener = argb -> { };
    private Consumer<String> messageListener = m -> { };

    public CanvasView(ProjectService projects, LayerService layers, DrawingService drawing, EventBus bus) {
        this.projects = projects;
        this.layers = layers;
        this.drawing = drawing;
        this.bus = bus;
        setOpaque(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));

        bus.subscribe("layer.changed", p -> invalidateImage());
        bus.subscribe("project.opened", p -> {
            zoom = 1.0;
            cancelGesture();
            invalidateImage();
            viewListener.run();
        });

        bus.subscribe("project.closed", p -> {
            cancelGesture();
            invalidateImage();
            viewListener.run();
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { onPress(e); }
            @Override public void mouseDragged(MouseEvent e) { onDrag(e); }
            @Override public void mouseReleased(MouseEvent e) { onRelease(e); }
            @Override public void mouseMoved(MouseEvent e) { hoverListener.accept(screenToCanvas(e.getPoint())); }
            @Override public void mouseWheelMoved(MouseWheelEvent e) { onWheel(e); }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), "cancel-gesture");
        getActionMap().put("cancel-gesture", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (dragStart != null) {
                    cancelGesture();
                    repaint();
                    messageListener.accept("Малювання скасовано");
                }
            }
        });
    }

    public void setTool(String tool) {
        this.tool = tool;
        cancelGesture();
    }

    public String getTool() { return tool; }

    public void setPickListener(java.util.function.IntConsumer listener) { this.pickListener = listener; }

    public void setMessageListener(Consumer<String> listener) { this.messageListener = listener; }

    public void setFontSize(int fontSize) { this.fontSize = fontSize; }

    public void setViewListener(Runnable listener) { this.viewListener = listener; }

    public void setHoverListener(Consumer<Point> listener) { this.hoverListener = listener; }

    public double getZoom() { return zoom; }

    public void setZoom(double value) {
        zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, value));
        revalidate();
        repaint();
        viewListener.run();
    }

    public void zoomIn() { setZoom(zoom * 1.25); }

    public void zoomOut() { setZoom(zoom / 1.25); }

    private int canvasWidth() {
        return projects.hasCurrent() ? (int) Math.round(projects.requireCurrent().getWidth() * zoom) : 0;
    }

    private int canvasHeight() {
        return projects.hasCurrent() ? (int) Math.round(projects.requireCurrent().getHeight() * zoom) : 0;
    }

    private int originX() { return Math.max(MARGIN, (getWidth() - canvasWidth()) / 2); }

    private int originY() { return Math.max(MARGIN, (getHeight() - canvasHeight()) / 2); }

    public Point screenToCanvas(Point p) {
        return new Point((int) Math.floor((p.x - originX()) / zoom), (int) Math.floor((p.y - originY()) / zoom));
    }

    public Point canvasToScreen(int x, int y) {
        return new Point(originX() + (int) Math.round(x * zoom), originY() + (int) Math.round(y * zoom));
    }

    @Override public Dimension getPreferredSize() {
        return new Dimension(canvasWidth() + 2 * MARGIN, canvasHeight() + 2 * MARGIN);
    }

    private void onPress(MouseEvent e) {
        if (!projects.hasCurrent() || e.getButton() != MouseEvent.BUTTON1) {
            return;
        }
        Point p = screenToCanvas(e.getPoint());
        if (DrawingService.TEXT.equals(tool)) {
            placeText(p);
            return;
        }
        if (DrawingService.FILL.equals(tool)) {
            try {
                if (!drawing.fillArea(p.x, p.y)) {
                    messageListener.accept("Заливка нічого не змінила");
                }
            } catch (RuntimeException ex) {
                reportError(ex);
            }
            return;
        }
        if (DrawingService.PIPETTE.equals(tool)) {
            pipette(p);
            return;
        }
        dragStart = p;
        dragCurrent = p;
        stroke.clear();
        stroke.add(p);
        repaint();
    }

    private void onDrag(MouseEvent e) {
        if (dragStart == null) {
            return;
        }
        Point p = screenToCanvas(e.getPoint());
        hoverListener.accept(p);
        if (isFreehand() && !p.equals(dragCurrent)) {
            stroke.add(p);
        }
        dragCurrent = p;
        repaint();
    }

    private void onRelease(MouseEvent e) {
        if (dragStart == null || e.getButton() != MouseEvent.BUTTON1) {
            return;
        }
        Point end = screenToCanvas(e.getPoint());
        Point start = dragStart;
        List<Point> points = new ArrayList<>(stroke);
        cancelGesture();
        try {
            if (isFreehand()) {
                if (!points.get(points.size() - 1).equals(end)) {
                    points.add(end);
                }
                drawing.stroke(tool, points);
            } else {
                drawing.draw(tool, start.x, start.y, end.x, end.y);
            }
        } catch (RuntimeException ex) {
            reportError(ex);
        }
        repaint();
    }

    private void onWheel(MouseWheelEvent e) {
        if (e.isControlDown()) {
            if (e.getWheelRotation() < 0) zoomIn(); else zoomOut();
            e.consume();
        } else if (getParent() != null) {
            getParent().dispatchEvent(SwingUtilities.convertMouseEvent(this, e, getParent()));
        }
    }

    private void pipette(Point p) {
        Project project = projects.requireCurrent();
        if (p.x < 0 || p.y < 0 || p.x >= project.getWidth() || p.y >= project.getHeight()) {
            return;
        }
        pickListener.accept(composite().getRGB(p.x, p.y));
    }

    private void placeText(Point p) {
        try {
            ILayer active = layers.active();
            if (active instanceof TextLayer existing && existing.contains(p.x, p.y)) {
                TextDialog.ask(this, "Редагувати текст", existing.spec())
                        .ifPresent(spec -> layers.updateText(layers.activeIndex(), spec));
                return;
            }
            DrawStyle style = drawing.style();
            TextSpec initial = new TextSpec("", style.font(), fontSize, false, false, style.color(), p.x, p.y);
            TextDialog.ask(this, "Додати текст", initial).ifPresent(spec ->
                    layers.addText("Текст " + (layers.layers().size() + 1), spec));
        } catch (RuntimeException ex) {
            reportError(ex);
        }
    }

    private boolean isFreehand() {
        return DrawingService.PENCIL.equals(tool) || DrawingService.ERASER.equals(tool);
    }

    private void cancelGesture() {
        dragStart = null;
        dragCurrent = null;
        stroke.clear();
    }

    private void reportError(RuntimeException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
        bus.publish("error", message);
    }

    private void invalidateImage() {
        dirty = true;
        revalidate();
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setColor(new Color(0x4A4A4A));
            g.fillRect(0, 0, getWidth(), getHeight());
            if (!projects.hasCurrent()) {
                paintHint(g);
                return;
            }
            int ox = originX(), oy = originY(), cw = canvasWidth(), ch = canvasHeight();
            g.setPaint(checkerboard());
            g.fillRect(ox, oy, cw, ch);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, zoom >= 1
                    ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
                    : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(composite(), ox, oy, cw, ch, null);
            g.setColor(Color.BLACK);
            g.drawRect(ox - 1, oy - 1, cw + 1, ch + 1);
            paintPreview(g, ox, oy);
        } finally {
            g.dispose();
        }
    }

    private void paintHint(Graphics2D g) {
        g.setColor(new Color(0xBBBBBB));
        g.setFont(getFont().deriveFont(Font.PLAIN, 16f));
        String text = "Створіть проєкт: Файл → Створити проєкт (Ctrl+N)";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, getHeight() / 2);
    }

    private void paintPreview(Graphics2D g, int ox, int oy) {
        if (dragStart == null) {
            return;
        }
        DrawStyle style = drawing.style();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean eraser = DrawingService.ERASER.equals(tool);
        Color outline = eraser ? new Color(255, 255, 255, 140) : new Color(style.color(), true);
        g.setColor(outline);
        g.setStroke(new BasicStroke((float) Math.max(1, style.lineWidth() * zoom),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double x1 = ox + (dragStart.x + 0.5) * zoom, y1 = oy + (dragStart.y + 0.5) * zoom;
        double x2 = ox + (dragCurrent.x + 0.5) * zoom, y2 = oy + (dragCurrent.y + 0.5) * zoom;
        switch (tool) {
            case DrawingService.PENCIL, DrawingService.ERASER -> {
                for (int i = 1; i < stroke.size(); i++) {
                    Point a = stroke.get(i - 1), b = stroke.get(i);
                    g.drawLine((int) (ox + (a.x + 0.5) * zoom), (int) (oy + (a.y + 0.5) * zoom),
                            (int) (ox + (b.x + 0.5) * zoom), (int) (oy + (b.y + 0.5) * zoom));
                }
                if (stroke.size() == 1) {
                    g.drawLine((int) x1, (int) y1, (int) x1, (int) y1);
                }
            }
            case DrawingService.LINE -> g.drawLine((int) x1, (int) y1, (int) x2, (int) y2);
            case DrawingService.RECT -> {
                Rectangle2D r = new Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2),
                        Math.abs(x2 - x1), Math.abs(y2 - y1));
                if (style.fill()) {
                    g.setColor(new Color(style.fillColor(), true));
                    g.fill(r);
                }
                if (style.outline()) {
                    g.setColor(outline);
                    g.draw(r);
                }
            }
            case DrawingService.ELLIPSE -> {
                Ellipse2D el = new Ellipse2D.Double(Math.min(x1, x2), Math.min(y1, y2),
                        Math.abs(x2 - x1), Math.abs(y2 - y1));
                if (style.fill()) {
                    g.setColor(new Color(style.fillColor(), true));
                    g.fill(el);
                }
                if (style.outline()) {
                    g.setColor(outline);
                    g.draw(el);
                }
            }
            default -> { }
        }
    }

    private static TexturePaint checkerboard() {
        BufferedImage tile = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = tile.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 16, 16);
        g.setColor(new Color(0xCCCCCC));
        g.fillRect(0, 0, 8, 8);
        g.fillRect(8, 8, 8, 8);
        g.dispose();
        return new TexturePaint(tile, new Rectangle2D.Double(0, 0, 16, 16));
    }

    private BufferedImage composite() {
        Project p = projects.requireCurrent();
        if (dirty || composite == null || composite.getWidth() != p.getWidth() || composite.getHeight() != p.getHeight()) {
            composite = new BufferedImage(p.getWidth(), p.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = composite.createGraphics();
            for (ILayer layer : layers.layers()) {
                if (!layer.isVisible() || layer.getOpacity() == 0) {
                    continue;
                }
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, layer.getOpacity() / 100f));
                g.drawImage(layerImage(layer, p.getWidth(), p.getHeight()), 0, 0, null);
            }
            g.dispose();
            dirty = false;
        }
        return composite;
    }

    private static BufferedImage layerImage(ILayer layer, int maxW, int maxH) {
        int w = Math.min(layer.width(), maxW), h = Math.min(layer.height(), maxH);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] data = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                data[y * w + x] = layer.getPixel(x, y);
            }
        }
        return img;
    }
}
