package com.jtlee.interview_ai.config;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InterviewDatabaseObjectMigrationTests {

    @Test
    void createsInterviewOverviewWithoutExposingSensitiveUserColumns() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:interview_objects;MODE=MySQL;DB_CLOSE_DELAY=-1");

        try (Connection connection = dataSource.getConnection();
             Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE sys_user(id BIGINT PRIMARY KEY, username VARCHAR(50), password VARCHAR(100), email VARCHAR(512))");
            sql.execute("CREATE TABLE resume(id BIGINT PRIMARY KEY, title VARCHAR(100))");
            sql.execute("CREATE TABLE interview(id BIGINT PRIMARY KEY, user_id BIGINT, resume_id BIGINT, job_type VARCHAR(50), difficulty VARCHAR(20), mode VARCHAR(20), status VARCHAR(30), total_questions INT, answered_questions INT, total_score DECIMAL(5,1), started_at DATETIME, finished_at DATETIME, created_at DATETIME)");
            sql.execute("CREATE TABLE interview_question(id BIGINT PRIMARY KEY, interview_id BIGINT)");
            sql.execute("CREATE TABLE answer(id BIGINT PRIMARY KEY, interview_question_id BIGINT, status VARCHAR(20))");
            sql.execute("CREATE TABLE evaluation(id BIGINT PRIMARY KEY, interview_id BIGINT, overall_score DECIMAL(5,1))");
            sql.execute("INSERT INTO sys_user VALUES(1, 'student', 'secret', 'encrypted-email')");
            sql.execute("INSERT INTO resume VALUES(2, 'Java 简历')");
            sql.execute("INSERT INTO interview VALUES(3, 1, 2, 'Java 后端', 'MEDIUM', 'QUESTION_BANK', 'IN_PROGRESS', 2, 1, NULL, NULL, NULL, CURRENT_TIMESTAMP)");
            sql.execute("INSERT INTO interview_question VALUES(4, 3), (5, 3)");
            sql.execute("INSERT INTO answer VALUES(6, 4, 'SUBMITTED')");
        }

        new InterviewDatabaseObjectMigration(dataSource).run(null);

        try (Connection connection = dataSource.getConnection();
             Statement sql = connection.createStatement();
             ResultSet result = sql.executeQuery("SELECT * FROM v_interview_overview")) {
            result.next();
            assertEquals("student", result.getString("username"));
            assertEquals(2, result.getInt("actual_question_count"));
            assertEquals(1, result.getInt("actual_answered_count"));
            assertEquals(0, result.findColumn("username") - result.findColumn("username"));
        }

        try (Connection connection = dataSource.getConnection();
             ResultSet columns = connection.getMetaData().getColumns(null, null, "V_INTERVIEW_OVERVIEW", "%")) {
            while (columns.next()) {
                String name = columns.getString("COLUMN_NAME");
                if ("PASSWORD".equalsIgnoreCase(name) || "EMAIL".equalsIgnoreCase(name)) {
                    throw new AssertionError("敏感字段不应出现在面试总览视图中: " + name);
                }
            }
        }
    }
}
