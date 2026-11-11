package com.jtlee.interview_ai.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

/**
 * 为已有数据库补齐统计视图。
 * 新数据库会由 01_schema.sql 创建；这里保证历史数据库升级后也能使用管理员统计接口。
 */
@Component
@Order(200)
public class DatabaseViewMigration implements ApplicationRunner {
    private final DataSource dataSource;

    public DatabaseViewMigration(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            // 使用 CREATE OR REPLACE 保证脚本可重复执行，并让视图定义与当前日志表结构保持一致。
            statement.executeUpdate("""
                    CREATE OR REPLACE VIEW v_ai_call_summary AS
                    SELECT COUNT(*) AS totalCalls,
                           COALESCE(SUM(CASE WHEN status = 'SUCCESS' THEN 1 ELSE 0 END), 0) AS successCalls,
                           COALESCE(SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END), 0) AS failedCalls,
                           COALESCE(SUM(total_tokens), 0) AS totalTokens,
                           COALESCE(ROUND(AVG(duration_ms)), 0) AS averageDurationMs
                    FROM ai_call_log
                    """);
        }
    }
}
