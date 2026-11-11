package com.jtlee.interview_ai.config;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import static org.junit.jupiter.api.Assertions.*;

class AiQuestionSchemaTests {
    @Test
    void migrationPreservesExistingRowsAndCanRunTwice() throws Exception {
        JdbcDataSource source = source("migration");
        try (Connection connection = source.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE interview_question(id BIGINT PRIMARY KEY, question_id BIGINT NOT NULL, question_content TEXT)");
            sql.execute("INSERT INTO interview_question VALUES (1, 7, 'original')");
            InterviewQuestionSchemaMigration migration = new InterviewQuestionSchemaMigration(source);
            migration.run(null);
            migration.run(null);
            sql.execute("INSERT INTO interview_question(id, question_id, reference_answer, keywords, ai_model) VALUES (2, NULL, 'answer', 'key', 'model')");
            try (ResultSet row = sql.executeQuery("SELECT question_id, question_content FROM interview_question WHERE id=1")) {
                assertTrue(row.next());
                assertEquals(7, row.getLong(1));
                assertEquals("original", row.getString(2));
            }
        }
    }

    @Test
    void recoveryOnlyResetsInterruptedAiGeneration() throws Exception {
        JdbcDataSource source = source("recovery");
        try (Connection connection = source.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE interview(id BIGINT PRIMARY KEY, mode VARCHAR(20), status VARCHAR(30))");
            sql.execute("INSERT INTO interview VALUES(1,'AI','GENERATING'), (2,'AI','IN_PROGRESS'), (3,'QUESTION_BANK','CREATED')");
            new AiGenerationRecovery(source).run(null);
            try (ResultSet rows = sql.executeQuery("SELECT status FROM interview ORDER BY id")) {
                assertTrue(rows.next()); assertEquals("GENERATION_FAILED", rows.getString(1));
                assertTrue(rows.next()); assertEquals("IN_PROGRESS", rows.getString(1));
                assertTrue(rows.next()); assertEquals("CREATED", rows.getString(1));
            }
        }
    }

    private JdbcDataSource source(String name) {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:" + name + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        return source;
    }
}
