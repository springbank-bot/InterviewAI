package com.jtlee.interview_ai.config;

import com.jtlee.interview_ai.service.EmailEncryptionService;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import java.sql.*;
import static org.junit.jupiter.api.Assertions.*;

class EmailEncryptionMigrationTests {
    private final EmailEncryptionService encryption = new EmailEncryptionService(
            "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");

    @Test void existingEmailsAreEncryptedAndRepeatMigrationPreservesCiphertext() throws Exception {
        JdbcDataSource source = source("email_migration");
        try (Connection connection = source.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE sys_user(id BIGINT PRIMARY KEY,email VARCHAR(100) UNIQUE)");
            sql.execute("INSERT INTO sys_user VALUES(1,'Test@Example.com'),(2,NULL),(3,'')");
            EmailEncryptionMigration migration = new EmailEncryptionMigration(source, encryption);
            migration.run(null);
            String stored;
            try (ResultSet row = sql.executeQuery("SELECT email,email_hash FROM sys_user WHERE id=1")) {
                assertTrue(row.next()); stored = row.getString(1);
                assertEquals("test@example.com", encryption.decrypt(stored));
                assertEquals(encryption.lookupHash("test@example.com"), row.getString(2));
            }
            migration.run(null);
            try (ResultSet row = sql.executeQuery("SELECT email FROM sys_user WHERE id=1")) {
                assertTrue(row.next()); assertEquals(stored, row.getString(1));
            }
            assertThrows(SQLException.class, () -> sql.execute("INSERT INTO sys_user(id,email,email_hash) SELECT 4,'other-ciphertext',email_hash FROM sys_user WHERE id=1"));
        }
    }

    @Test void duplicateNormalizedEmailsRollBackDataMigration() throws Exception {
        JdbcDataSource source = source("email_duplicates");
        try (Connection connection = source.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE sys_user(id BIGINT PRIMARY KEY,email VARCHAR(100))");
            sql.execute("INSERT INTO sys_user VALUES(1,'Test@Example.com'),(2,'test@example.com')");
            assertThrows(IllegalStateException.class, () -> new EmailEncryptionMigration(source, encryption).run(null));
            try (ResultSet row = sql.executeQuery("SELECT email FROM sys_user WHERE id=1")) {
                assertTrue(row.next()); assertEquals("Test@Example.com", row.getString(1));
            }
        }
    }

    private JdbcDataSource source(String name) {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:" + name + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        return source;
    }
}
