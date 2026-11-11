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
}
