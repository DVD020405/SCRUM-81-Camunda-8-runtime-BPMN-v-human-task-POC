package com.bankai15.poc.scrum82;

import java.sql.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("scrum82")
public class MockResultRepository {
    private final String url, user, password;
    public MockResultRepository(@Value("${scrum82.db-url}") String url,
            @Value("${scrum82.db-user}") String user,
            @Value("${scrum82.db-password}") String password) {
        this.url = url; this.user = user; this.password = password;
    }
    private Connection connection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
    // The entire business effect and uniqueness check occur in one DB transaction.
    public boolean saveOnce(String operationId, String exceptionId) throws SQLException {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            try {
                int inserted;
                try (PreparedStatement p = c.prepareStatement("""
                    INSERT INTO mock_results(operation_id, exception_id, result)
                    VALUES (?, ?, 'MOCK_PROCESSED')
                    ON CONFLICT (operation_id) DO NOTHING
                    """)) {
                    p.setQueryTimeout(5);
                    p.setString(1, operationId); p.setString(2, exceptionId);
                    inserted = p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement("""
                    SELECT exception_id, result FROM mock_results WHERE operation_id = ?
                    """)) {
                    p.setQueryTimeout(5); p.setString(1, operationId);
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next() || !exceptionId.equals(r.getString(1))
                                || !"MOCK_PROCESSED".equals(r.getString(2))) {
                            throw new IllegalStateException("OPERATION_ID_CONFLICT");
                        }
                    }
                }
                c.commit(); // Return only after commit succeeds.
                return inserted == 1;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
    }
    public Map<String,Object> find(String id) throws SQLException {
        var rows = new ArrayList<Map<String,Object>>();
        try (Connection c = connection(); PreparedStatement p = c.prepareStatement("""
                SELECT operation_id, exception_id, result, created_at
                FROM mock_results WHERE operation_id = ?
                """)) {
            p.setQueryTimeout(5); p.setString(1, id);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) rows.add(Map.of("operationId", r.getString(1),
                        "exceptionId", r.getString(2), "result", r.getString(3),
                        "createdAt", r.getTimestamp(4).toInstant().toString()));
            }
        }
        return Map.of("count", rows.size(), "rows", rows);
    }
    public void check() throws SQLException {
        try (Connection c = connection(); Statement s = c.createStatement()) {
            s.setQueryTimeout(5);
            try (ResultSet r = s.executeQuery("SELECT COUNT(*) FROM mock_results")) { r.next(); }
        }
    }
}
