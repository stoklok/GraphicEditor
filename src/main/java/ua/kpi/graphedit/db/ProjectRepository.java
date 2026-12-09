package ua.kpi.graphedit.db;

import ua.kpi.graphedit.model.Project;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProjectRepository {
    private static final String INSERT =
            "INSERT INTO Projects(name, width, height, background, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String SELECT_BY_ID =
            "SELECT id, name, width, height, background FROM Projects WHERE id = ?";
    private static final String SELECT_BY_NAME =
            "SELECT id, name, width, height, background FROM Projects WHERE name = ?";
    private static final String SELECT_ALL =
            "SELECT id, name, width, height, updated_at FROM Projects ORDER BY updated_at DESC, id DESC";
    private static final String TOUCH = "UPDATE Projects SET updated_at = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM Projects WHERE id = ?";

    public record ProjectInfo(long id, String name, int width, int height, String updatedAt) { }

    private final DatabaseContext db;

    public ProjectRepository(DatabaseContext db) {
        this.db = db;
    }

    public long insert(Project project) {
        String now = Instant.now().toString();
        try (PreparedStatement ps = db.connection().prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, project.getName());
            ps.setInt(2, project.getWidth());
            ps.setInt(3, project.getHeight());
            ps.setString(4, project.getBackground());
            ps.setString(5, now);
            ps.setString(6, now);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                long id = keys.getLong(1);
                project.setId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося зберегти проєкт «" + project.getName() + "»", e);
        }
    }

    public Optional<Project> findById(long id) {
        try (PreparedStatement ps = db.connection().prepareStatement(SELECT_BY_ID)) {
            ps.setLong(1, id);
            return readProject(ps);
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося прочитати проєкт " + id, e);
        }
    }

    public Optional<Project> findByName(String name) {
        try (PreparedStatement ps = db.connection().prepareStatement(SELECT_BY_NAME)) {
            ps.setString(1, name);
            return readProject(ps);
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося прочитати проєкт «" + name + "»", e);
        }
    }

    private static Optional<Project> readProject(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return Optional.empty();
            }
            Project p = new Project(rs.getString("name"), rs.getInt("width"),
                    rs.getInt("height"), rs.getString("background"));
            p.setId(rs.getLong("id"));
            return Optional.of(p);
        }
    }

    public List<ProjectInfo> findAll() {
        List<ProjectInfo> result = new ArrayList<>();
        try (PreparedStatement ps = db.connection().prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new ProjectInfo(rs.getLong("id"), rs.getString("name"),
                        rs.getInt("width"), rs.getInt("height"), rs.getString("updated_at")));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося прочитати список проєктів", e);
        }
    }

    public void touch(long id) {
        try (PreparedStatement ps = db.connection().prepareStatement(TOUCH)) {
            ps.setString(1, Instant.now().toString());
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося оновити проєкт " + id, e);
        }
    }

    public void delete(long id) {
        try (PreparedStatement ps = db.connection().prepareStatement(DELETE)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося видалити проєкт " + id, e);
        }
    }
}
