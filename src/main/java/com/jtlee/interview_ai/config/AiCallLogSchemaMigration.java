package com.jtlee.interview_ai.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.sql.*;
import java.util.HashSet;
import java.util.Set;

@Component
@Order(100)
public class AiCallLogSchemaMigration implements ApplicationRunner {
    private final DataSource dataSource;
    public AiCallLogSchemaMigration(DataSource dataSource) { this.dataSource = dataSource; }

    @Override public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement sql = connection.createStatement()) {
            String table = findTable(connection, "ai_call_log");
            if (table == null) {
                sql.executeUpdate("CREATE TABLE ai_call_log (" +
                        "id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NULL, interview_id BIGINT NULL," +
                        "operation VARCHAR(40) NOT NULL, model VARCHAR(100) NULL, status VARCHAR(20) NOT NULL," +
                        "prompt_tokens INT NULL, completion_tokens INT NULL, total_tokens INT NULL," +
                        "duration_ms BIGINT NULL, error_message VARCHAR(1000) NULL, created_at DATETIME NOT NULL," +
                        "INDEX idx_ai_call_log_created_at (created_at), INDEX idx_ai_call_log_user_id (user_id))");
                return;
            }
            Set<String> columns = new HashSet<>();
            try (ResultSet result = connection.getMetaData().getColumns(connection.getCatalog(), null, table, "%")) {
                while (result.next()) columns.add(result.getString("COLUMN_NAME").toLowerCase());
            }
            addIfMissing(sql, columns, "user_id", "BIGINT NULL");
            addIfMissing(sql, columns, "interview_id", "BIGINT NULL");
            addIfMissing(sql, columns, "operation", "VARCHAR(40) NULL");
            addIfMissing(sql, columns, "model", "VARCHAR(100) NULL");
            addIfMissing(sql, columns, "status", "VARCHAR(20) NULL");
            addIfMissing(sql, columns, "prompt_tokens", "INT NULL");
            addIfMissing(sql, columns, "completion_tokens", "INT NULL");
            addIfMissing(sql, columns, "total_tokens", "INT NULL");
            addIfMissing(sql, columns, "duration_ms", "BIGINT NULL");
            addIfMissing(sql, columns, "error_message", "VARCHAR(1000) NULL");
            addIfMissing(sql, columns, "created_at", "DATETIME NULL");

            backfillLegacyColumns(sql, columns);
            relaxLegacyRequiredColumns(connection, sql, columns);
        }
    }

    private void backfillLegacyColumns(Statement sql, Set<String> columns) throws SQLException {
        copyIfPresent(sql, columns, "operation", "call_type");
        copyIfPresent(sql, columns, "model", "model_name");
        copyIfPresent(sql, columns, "prompt_tokens", "request_tokens");
        copyIfPresent(sql, columns, "completion_tokens", "response_tokens");
        copyIfPresent(sql, columns, "duration_ms", "duration");

        if (columns.contains("total_tokens")
                && columns.contains("request_tokens")
                && columns.contains("response_tokens")) {
            sql.executeUpdate("UPDATE ai_call_log SET total_tokens = " +
                    "COALESCE(total_tokens, COALESCE(request_tokens, 0) + COALESCE(response_tokens, 0))");
        }
    }

    private void copyIfPresent(Statement sql, Set<String> columns, String target, String legacy)
            throws SQLException {
        if (columns.contains(target) && columns.contains(legacy)) {
            sql.executeUpdate("UPDATE ai_call_log SET " + target +
                    " = COALESCE(" + target + ", " + legacy + ")");
        }
    }

    private void relaxLegacyRequiredColumns(Connection connection, Statement sql, Set<String> columns)
            throws SQLException {
        if (!columns.contains("call_type")) return;

        String database = connection.getMetaData().getDatabaseProductName().toLowerCase();
        if (database.contains("mysql")) {
            sql.executeUpdate("ALTER TABLE ai_call_log MODIFY call_type VARCHAR(30) NULL");
            sql.executeUpdate("ALTER TABLE ai_call_log MODIFY error_message VARCHAR(1000) NULL");
        } else if (database.contains("h2")) {
            sql.executeUpdate("ALTER TABLE ai_call_log ALTER COLUMN call_type DROP NOT NULL");
        }
    }
    private String findTable(Connection c, String expected) throws SQLException {
        try (ResultSet tables = c.getMetaData().getTables(c.getCatalog(), null, "%", new String[]{"TABLE"})) {
            while (tables.next()) if (expected.equalsIgnoreCase(tables.getString("TABLE_NAME"))) return tables.getString("TABLE_NAME");
        }
        return null;
    }
    private void addIfMissing(Statement sql, Set<String> columns, String name, String definition) throws SQLException {
        if (!columns.contains(name)) {
            sql.executeUpdate("ALTER TABLE ai_call_log ADD COLUMN " + name + " " + definition);
            columns.add(name);
        }
    }
}
