package com.jtlee.interview_ai.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Component
public class InterviewQuestionSchemaMigration implements ApplicationRunner {

    private final DataSource dataSource;

    public InterviewQuestionSchemaMigration(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments arguments) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            String table = findTable(connection, "interview_question");

            if (table == null) {
                return;
            }

            Map<String, ColumnInfo> columns = readColumns(connection, table);

            try (Statement statement = connection.createStatement()) {
                if (!columns.containsKey("reference_answer")) {
                    statement.executeUpdate("ALTER TABLE interview_question ADD COLUMN reference_answer TEXT NULL");
                }
                if (!columns.containsKey("keywords")) {
                    statement.executeUpdate("ALTER TABLE interview_question ADD COLUMN keywords VARCHAR(500) NULL");
                }
                if (!columns.containsKey("ai_model")) {
                    statement.executeUpdate("ALTER TABLE interview_question ADD COLUMN ai_model VARCHAR(100) NULL");
                }

                ColumnInfo questionId = columns.get("question_id");
                if (questionId != null && !questionId.nullable()) {
                    statement.executeUpdate(
                            "ALTER TABLE interview_question MODIFY COLUMN question_id "
                                    + questionId.typeName() + " NULL"
                    );
                }
            }
        }
    }

    private String findTable(Connection connection, String expected) throws Exception {
        try (ResultSet tables = connection.getMetaData().getTables(
                connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
            while (tables.next()) {
                String name = tables.getString("TABLE_NAME");
                if (expected.equalsIgnoreCase(name)) {
                    return name;
                }
            }
        }
        return null;
    }

    private Map<String, ColumnInfo> readColumns(
            Connection connection,
            String table
    ) throws Exception {
        Map<String, ColumnInfo> columns = new HashMap<>();
        DatabaseMetaData metadata = connection.getMetaData();

        try (ResultSet result = metadata.getColumns(
                connection.getCatalog(), null, table, "%")) {
            while (result.next()) {
                String name = result.getString("COLUMN_NAME")
                        .toLowerCase(Locale.ROOT);
                boolean nullable = result.getInt("NULLABLE")
                        != DatabaseMetaData.columnNoNulls;
                columns.put(name, new ColumnInfo(
                        result.getString("TYPE_NAME"), nullable));
            }
        }
        return columns;
    }

    private record ColumnInfo(String typeName, boolean nullable) {
    }
}
