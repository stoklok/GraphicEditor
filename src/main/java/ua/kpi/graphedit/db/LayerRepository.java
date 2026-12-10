package ua.kpi.graphedit.db;

import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.effects.RasterImage;
import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.LayerProxy;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.model.TextLayer;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LayerRepository {
    private static final String INSERT_LAYER =
            "INSERT INTO Layers(project_id, name, type, position, opacity, visible, locked, effects, text_content, font) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String INSERT_IMAGE =
            "INSERT INTO LayerImages(layer_id, width, height, pixels) VALUES (?, ?, ?, ?)";
    private static final String SELECT_BY_PROJECT =
            "SELECT id, name, type, position, opacity, visible, locked, effects, text_content, font "
                    + "FROM Layers WHERE project_id = ? ORDER BY position";
    private static final String SELECT_BY_ID =
            "SELECT id, name, type, position, opacity, visible, locked, effects, text_content, font "
                    + "FROM Layers WHERE id = ?";
    private static final String SELECT_IMAGE =
            "SELECT width, height, pixels FROM LayerImages WHERE layer_id = ?";
    private static final String DELETE_BY_PROJECT = "DELETE FROM Layers WHERE project_id = ?";

    public record LayerRecord(long id, String name, String type, int position, int opacity,
                              boolean visible, boolean locked, String effects,
                              String textContent, String font) { }

    private final DatabaseContext db;

    public LayerRepository(DatabaseContext db) {
        this.db = db;
    }

    public long insert(long projectId, int position, ILayer layer) {
        ILayer real = layer instanceof LayerProxy proxy ? proxy.unwrap() : layer;
        boolean raster = real instanceof RasterLayer;
        String effects = raster ? String.join(",", ((RasterLayer) real).effects()) : "";
        String text = real instanceof TextLayer t ? t.getText() : null;
        String font = real instanceof TextLayer t ? t.spec().encodeFont() : null;
        try (PreparedStatement ps = db.connection().prepareStatement(INSERT_LAYER, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, projectId);
            ps.setString(2, layer.getName());
            ps.setString(3, raster ? "RASTER" : "TEXT");
            ps.setInt(4, position);
            ps.setInt(5, real.getOpacity());
            ps.setInt(6, real.isVisible() ? 1 : 0);
            ps.setInt(7, layer.isLocked() ? 1 : 0);
            ps.setString(8, effects);
            ps.setString(9, text);
            ps.setString(10, font);
            ps.executeUpdate();
            long id;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                id = keys.getLong(1);
            }
            if (raster) {
                insertImage(id, ((RasterLayer) real).base());
            }
            return id;
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося зберегти шар «" + layer.getName() + "»", e);
        }
    }

    private void insertImage(long layerId, RasterImage base) throws SQLException {
        try (PreparedStatement ps = db.connection().prepareStatement(INSERT_IMAGE)) {
            ps.setLong(1, layerId);
            ps.setInt(2, base.width());
            ps.setInt(3, base.height());
            ps.setBytes(4, PixelCodec.encode(base));
            ps.executeUpdate();
        }
    }

    public List<LayerRecord> findByProject(long projectId) {
        List<LayerRecord> result = new ArrayList<>();
        try (PreparedStatement ps = db.connection().prepareStatement(SELECT_BY_PROJECT)) {
            ps.setLong(1, projectId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(readRecord(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося прочитати шари проєкту " + projectId, e);
        }
    }

    public Optional<LayerRecord> findById(long layerId) {
        try (PreparedStatement ps = db.connection().prepareStatement(SELECT_BY_ID)) {
            ps.setLong(1, layerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(readRecord(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося прочитати шар " + layerId, e);
        }
    }

    private static LayerRecord readRecord(ResultSet rs) throws SQLException {
        return new LayerRecord(rs.getLong("id"), rs.getString("name"), rs.getString("type"),
                rs.getInt("position"), rs.getInt("opacity"), rs.getInt("visible") == 1,
                rs.getInt("locked") == 1, rs.getString("effects"),
                rs.getString("text_content"), rs.getString("font"));
    }

    public ILayer load(LayerRecord r, int canvasWidth, int canvasHeight) {
        if ("TEXT".equals(r.type())) {
            TextLayer layer = new TextLayer(r.name(), canvasWidth, canvasHeight,
                    ua.kpi.graphedit.model.TextSpec.decode(r.textContent(), r.font()));
            applyCommon(layer, r);
            return layer;
        }
        RasterLayer layer = new RasterLayer(r.name(), readImage(r.id()));
        for (String code : r.effects().split(",")) {
            if (!code.isBlank()) {
                layer.applyEffect(EffectType.valueOf(code.trim()));
            }
        }
        applyCommon(layer, r);
        return layer;
    }

    private static void applyCommon(ILayer layer, LayerRecord r) {
        if (layer instanceof RasterLayer raster) {
            raster.setOpacity(r.opacity());
            raster.setVisible(r.visible());
        } else if (layer instanceof TextLayer text) {
            text.setOpacity(r.opacity());
            text.setVisible(r.visible());
        }
        layer.setLocked(r.locked());
    }

    private RasterImage readImage(long layerId) {
        try (PreparedStatement ps = db.connection().prepareStatement(SELECT_IMAGE)) {
            ps.setLong(1, layerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataAccessException("Для шару " + layerId + " немає зображення", null);
                }
                return PixelCodec.decode(rs.getBytes("pixels"), rs.getInt("width"), rs.getInt("height"));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося прочитати пікселі шару " + layerId, e);
        }
    }

    public void deleteByProject(long projectId) {
        try (PreparedStatement ps = db.connection().prepareStatement(DELETE_BY_PROJECT)) {
            ps.setLong(1, projectId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося видалити шари проєкту " + projectId, e);
        }
    }
}
