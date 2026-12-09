package ua.kpi.graphedit.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseContext implements AutoCloseable {
    private static final int SCHEMA_VERSION = 1;
    private final Connection connection;

    public DatabaseContext(String path) throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite:" + path);
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        migrate();
    }

    public Connection connection() { return connection; }

    @FunctionalInterface
    public interface TransactionalWork {
        void run(Connection c) throws SQLException;
    }

    public void inTransaction(TransactionalWork work) throws SQLException {
        connection.setAutoCommit(false);
        try {
            work.run(connection);
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private void migrate() throws SQLException {
        if (readUserVersion() >= SCHEMA_VERSION && tableExists("Projects")) {
            return;
        }
        try (Statement st = connection.createStatement()) {
            for (String sql : readSchema().split(";")) {
                if (!sql.isBlank()) {
                    st.execute(sql.trim());
                }
            }
            st.execute("PRAGMA user_version = " + SCHEMA_VERSION);
        }
        if (!tableExists("Projects")) {
            throw new SQLException("Схему бази даних не створено (user_version = " + readUserVersion() + ")");
        }
    }

    private int readUserVersion() throws SQLException {
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private boolean tableExists(String name) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static String readSchema() {
        try (InputStream in = DatabaseContext.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new IllegalStateException("Не знайдено ресурс schema.sql");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Не вдалося прочитати schema.sql", e);
        }
    }

    @Override public void close() throws SQLException { connection.close(); }
}
