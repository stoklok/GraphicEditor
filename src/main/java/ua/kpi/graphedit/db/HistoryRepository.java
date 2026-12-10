package ua.kpi.graphedit.db;

import ua.kpi.graphedit.model.JournalEntry;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class HistoryRepository {
    private static final String INSERT =
            "INSERT INTO History(project_id, seq, action, payload, created_at) VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT =
            "SELECT action, payload, created_at FROM History WHERE project_id = ? ORDER BY seq";
    private static final String DELETE = "DELETE FROM History WHERE project_id = ?";

    private final DatabaseContext db;

    public HistoryRepository(DatabaseContext db) {
        this.db = db;
    }

    public void replace(long projectId, List<JournalEntry> entries) {
        try (PreparedStatement delete = db.connection().prepareStatement(DELETE)) {
            delete.setLong(1, projectId);
            delete.executeUpdate();
            try (PreparedStatement insert = db.connection().prepareStatement(INSERT)) {
                int seq = 1;
                for (JournalEntry e : entries) {
                    insert.setLong(1, projectId);
                    insert.setInt(2, seq++);
                    insert.setString(3, e.action());
                    insert.setString(4, e.description());
                    insert.setString(5, e.time());
                    insert.addBatch();
                }
                insert.executeBatch();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося зберегти журнал дій проєкту " + projectId, e);
        }
    }

    public List<JournalEntry> findByProject(long projectId) {
        List<JournalEntry> result = new ArrayList<>();
        try (PreparedStatement ps = db.connection().prepareStatement(SELECT)) {
            ps.setLong(1, projectId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new JournalEntry(rs.getString("action"), rs.getString("payload"), rs.getString("created_at")));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Не вдалося прочитати журнал дій проєкту " + projectId, e);
        }
    }
}
