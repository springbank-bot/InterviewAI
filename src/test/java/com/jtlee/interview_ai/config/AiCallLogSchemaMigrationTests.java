package com.jtlee.interview_ai.config;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import java.sql.*;
import static org.junit.jupiter.api.Assertions.*;

class AiCallLogSchemaMigrationTests {
    @Test void createsLogTableAndCanRunTwice() throws Exception {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:ai_log;MODE=MySQL;DB_CLOSE_DELAY=-1");
        AiCallLogSchemaMigration migration = new AiCallLogSchemaMigration(source);
        migration.run(null);
        migration.run(null);
        try (Connection connection = source.getConnection(); Statement sql = connection.createStatement()) {
            sql.executeUpdate("INSERT INTO ai_call_log(user_id,interview_id,operation,model,status,prompt_tokens,completion_tokens,total_tokens,duration_ms,created_at) " +
                    "VALUES(1,2,'EVALUATION','model','SUCCESS',10,5,15,123,CURRENT_TIMESTAMP)");
            try (ResultSet result = sql.executeQuery("SELECT total_tokens,duration_ms FROM ai_call_log")) {
                assertTrue(result.next()); assertEquals(15, result.getInt(1)); assertEquals(123, result.getLong(2));
            }
        }
    }

    @Test void migratesLegacyColumnsAndAllowsNewFormatInserts() throws Exception {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:legacy_ai_log;MODE=MySQL;DB_CLOSE_DELAY=-1");

        try (Connection connection = source.getConnection(); Statement sql = connection.createStatement()) {
            sql.executeUpdate("""
                    CREATE TABLE ai_call_log (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        user_id BIGINT NULL, interview_id BIGINT NULL,
                        call_type VARCHAR(30) NOT NULL,
                        prompt_summary VARCHAR(500) NULL,
                        model_name VARCHAR(50) NULL,
                        request_tokens INT NOT NULL DEFAULT 0,
                        response_tokens INT NOT NULL DEFAULT 0,
                        status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
                        error_message VARCHAR(500) NULL,
                        duration INT NOT NULL DEFAULT 0,
                        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            sql.executeUpdate("""
                    INSERT INTO ai_call_log(
                        user_id, interview_id, call_type, model_name, request_tokens,
                        response_tokens, status, duration, created_at
                    ) VALUES(2, 9, 'QUESTION_GENERATION', 'deepseek-chat', 120, 30,
                             'SUCCESS', 456, CURRENT_TIMESTAMP)
                    """);
        }

        AiCallLogSchemaMigration migration = new AiCallLogSchemaMigration(source);
        migration.run(null);
        migration.run(null);

        try (Connection connection = source.getConnection(); Statement sql = connection.createStatement()) {
            try (ResultSet result = sql.executeQuery("""
                    SELECT operation, model, prompt_tokens, completion_tokens, total_tokens, duration_ms
                    FROM ai_call_log WHERE id = 1
                    """)) {
                assertTrue(result.next());
                assertEquals("QUESTION_GENERATION", result.getString(1));
                assertEquals("deepseek-chat", result.getString(2));
                assertEquals(120, result.getInt(3));
                assertEquals(30, result.getInt(4));
                assertEquals(150, result.getInt(5));
                assertEquals(456, result.getLong(6));
            }

            sql.executeUpdate("""
                    INSERT INTO ai_call_log(
                        user_id, interview_id, operation, model, status, total_tokens, duration_ms, created_at
                    ) VALUES(3, 10, 'EVALUATION', 'deepseek-flash', 'SUCCESS', 88, 900, CURRENT_TIMESTAMP)
                    """);
            try (ResultSet result = sql.executeQuery(
                    "SELECT call_type, operation FROM ai_call_log WHERE id = 2")) {
                assertTrue(result.next());
                assertNull(result.getString(1));
                assertEquals("EVALUATION", result.getString(2));
            }
        }
    }
}
