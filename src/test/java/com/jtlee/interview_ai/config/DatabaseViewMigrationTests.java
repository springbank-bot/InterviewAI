package com.jtlee.interview_ai.config;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseViewMigrationTests {

    @Test
    void createsRepeatableAiCallSummaryView() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:view_migration;MODE=MySQL;DB_CLOSE_DELAY=-1");

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE ai_call_log (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        status VARCHAR(20) NOT NULL,
                        total_tokens INT NULL,
                        duration_ms BIGINT NULL
                    )
                    """);
            statement.executeUpdate("""
                    INSERT INTO ai_call_log(status, total_tokens, duration_ms)
                    VALUES ('SUCCESS', 100, 1000), ('SUCCESS', 50, 2000), ('FAILED', NULL, 3000)
                    """);
        }

        DatabaseViewMigration migration = new DatabaseViewMigration(dataSource);
        migration.run(null);
        migration.run(null); // CREATE OR REPLACE 必须允许启动时重复执行。

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM v_ai_call_summary")) {
            result.next();
            assertEquals(3, result.getLong("totalCalls"));
            assertEquals(2, result.getLong("successCalls"));
            assertEquals(1, result.getLong("failedCalls"));
            assertEquals(150, result.getLong("totalTokens"));
            assertEquals(2000, result.getLong("averageDurationMs"));
        }
    }
}
