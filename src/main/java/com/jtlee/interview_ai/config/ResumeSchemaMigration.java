package com.jtlee.interview_ai.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Additive, repeatable upgrade for existing resume tables. */
@Component
public class ResumeSchemaMigration implements ApplicationRunner {
    private final DataSource dataSource;
    public ResumeSchemaMigration(DataSource dataSource) { this.dataSource = dataSource; }

    @Override
    public void run(ApplicationArguments arguments) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            String table = null;
            try (ResultSet tables = connection.getMetaData().getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
                while (tables.next()) {
                    if ("resume".equalsIgnoreCase(tables.getString("TABLE_NAME"))) {
                        table = tables.getString("TABLE_NAME"); break;
                    }
                }
            }
            // The isolated context test has no business tables.
            if (table == null) return;
            Set<String> columns = new HashSet<>();
            try (ResultSet result = connection.getMetaData().getColumns(connection.getCatalog(), null, table, "%")) {
                while (result.next()) columns.add(result.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
            }
            try (Statement statement = connection.createStatement()) {
                if (!columns.contains("school")) statement.executeUpdate("ALTER TABLE resume ADD COLUMN school VARCHAR(100) NULL");
                if (!columns.contains("graduation_year")) statement.executeUpdate("ALTER TABLE resume ADD COLUMN graduation_year INT NULL");
            }
        }
    }
}
