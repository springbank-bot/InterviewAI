package com.jtlee.interview_ai.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Creates the interview overview view and MySQL routines for existing databases. */
@Component
@Order(300)
public class InterviewDatabaseObjectMigration implements ApplicationRunner {
    private static final Set<String> REQUIRED_TABLES = Set.of(
            "sys_user", "resume", "interview", "interview_question", "answer", "evaluation"
    );

    private final DataSource dataSource;

    public InterviewDatabaseObjectMigration(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            if (!readTables(connection).containsAll(REQUIRED_TABLES)) return;

            try (Statement statement = connection.createStatement()) {
                // 视图不暴露密码和邮箱密文，可供后台报表安全复用。
                statement.executeUpdate("""
                        CREATE OR REPLACE VIEW v_interview_overview AS
                        SELECT i.id AS interview_id, i.user_id, u.username,
                               i.resume_id, r.title AS resume_title, i.job_type,
                               i.difficulty, i.mode, i.status, i.total_questions,
                               i.answered_questions,
                               COUNT(DISTINCT iq.id) AS actual_question_count,
                               COUNT(DISTINCT CASE WHEN a.status IN ('SUBMITTED', 'EVALUATED') THEN a.id END)
                                   AS actual_answered_count,
                               i.total_score, e.overall_score AS evaluation_score,
                               i.started_at, i.finished_at, i.created_at
                        FROM interview i
                        JOIN sys_user u ON u.id = i.user_id
                        LEFT JOIN resume r ON r.id = i.resume_id
                        LEFT JOIN interview_question iq ON iq.interview_id = i.id
                        LEFT JOIN answer a ON a.interview_question_id = iq.id
                        LEFT JOIN evaluation e ON e.interview_id = i.id
                        GROUP BY i.id, i.user_id, u.username, i.resume_id, r.title,
                                 i.job_type, i.difficulty, i.mode, i.status,
                                 i.total_questions, i.answered_questions, i.total_score,
                                 e.overall_score, i.started_at, i.finished_at, i.created_at
                        """);
            }

            // H2 用于自动化测试；存储过程和触发器使用 MySQL 专有语法，只在生产数据库安装。
            if (!isMySql(connection.getMetaData())) return;
            installMySqlRoutineAndTriggers(connection);
        }
    }

    private void installMySqlRoutineAndTriggers(Connection connection) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DROP TRIGGER IF EXISTS trg_answer_after_insert");
            statement.executeUpdate("DROP TRIGGER IF EXISTS trg_answer_after_update");
            statement.executeUpdate("DROP TRIGGER IF EXISTS trg_answer_after_delete");
            statement.executeUpdate("DROP PROCEDURE IF EXISTS sp_recalculate_interview_progress");

            // JDBC 执行存储程序时不需要 DELIMITER；该指令只供 mysql 客户端解析脚本使用。
            statement.executeUpdate("""
                    CREATE PROCEDURE sp_recalculate_interview_progress(IN p_interview_id BIGINT)
                    SQL SECURITY INVOKER
                    UPDATE interview i
                    SET i.answered_questions = (
                        SELECT COUNT(*) FROM answer a
                        WHERE a.interview_id = p_interview_id
                          AND a.status IN ('SUBMITTED', 'EVALUATED')
                    )
                    WHERE i.id = p_interview_id
                    """);
            statement.executeUpdate("""
                    CREATE TRIGGER trg_answer_after_insert AFTER INSERT ON answer
                    FOR EACH ROW CALL sp_recalculate_interview_progress(NEW.interview_id)
                    """);
            statement.executeUpdate("""
                    CREATE TRIGGER trg_answer_after_update AFTER UPDATE ON answer
                    FOR EACH ROW BEGIN
                        CALL sp_recalculate_interview_progress(NEW.interview_id);
                        IF OLD.interview_id <> NEW.interview_id THEN
                            CALL sp_recalculate_interview_progress(OLD.interview_id);
                        END IF;
                    END
                    """);
            statement.executeUpdate("""
                    CREATE TRIGGER trg_answer_after_delete AFTER DELETE ON answer
                    FOR EACH ROW CALL sp_recalculate_interview_progress(OLD.interview_id)
                    """);
        }
    }

    private Set<String> readTables(Connection connection) throws Exception {
        Set<String> tables = new HashSet<>();
        try (ResultSet result = connection.getMetaData().getTables(
                connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
            while (result.next()) {
                tables.add(result.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
            }
        }
        return tables;
    }

    private boolean isMySql(DatabaseMetaData metadata) throws Exception {
        return metadata.getDatabaseProductName().toLowerCase(Locale.ROOT).contains("mysql");
    }
}
