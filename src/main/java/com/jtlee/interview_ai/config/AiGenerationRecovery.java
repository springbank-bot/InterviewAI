package com.jtlee.interview_ai.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/** Recovery for the current single-server deployment after interrupted requests. */
@Component
public class AiGenerationRecovery implements ApplicationRunner {
    private final DataSource dataSource;

    public AiGenerationRecovery(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection();
             ResultSet tables = connection.getMetaData().getTables(
                     connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
            while (tables.next()) {
                if ("interview".equalsIgnoreCase(tables.getString("TABLE_NAME"))) {
                    try (Statement statement = connection.createStatement()) {
                        statement.executeUpdate("UPDATE interview SET status = 'GENERATION_FAILED' WHERE mode = 'AI' AND status = 'GENERATING'");
                    }
                    return;
                }
            }
        }
    }
}
