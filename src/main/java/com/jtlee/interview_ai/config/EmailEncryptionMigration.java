package com.jtlee.interview_ai.config;

import com.jtlee.interview_ai.service.EmailEncryptionService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.sql.*;
import java.util.HashSet;
import java.util.Set;

/** Repeatable migration; ciphertext and lookup hash are committed together. */
@Component
public class EmailEncryptionMigration implements ApplicationRunner {
    private final DataSource source;
    private final EmailEncryptionService encryption;
    public EmailEncryptionMigration(DataSource source, EmailEncryptionService encryption) {
        this.source = source;
        this.encryption = encryption;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = source.getConnection()) {
            String table = null;
            try (ResultSet tables = connection.getMetaData().getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
                while (tables.next()) if ("sys_user".equalsIgnoreCase(tables.getString("TABLE_NAME"))) table = tables.getString("TABLE_NAME");
            }
            if (table == null) return;
            boolean hashExists = false;
            int emailSize = 0;
            try (ResultSet columns = connection.getMetaData().getColumns(connection.getCatalog(), null, table, "%")) {
                while (columns.next()) {
                    if ("email_hash".equalsIgnoreCase(columns.getString("COLUMN_NAME"))) hashExists = true;
                    if ("email".equalsIgnoreCase(columns.getString("COLUMN_NAME"))) emailSize = columns.getInt("COLUMN_SIZE");
                }
            }
            try (Statement sql = connection.createStatement()) {
                if (emailSize < 512) sql.executeUpdate("ALTER TABLE sys_user MODIFY COLUMN email VARCHAR(512) NULL");
                if (!hashExists) sql.executeUpdate("ALTER TABLE sys_user ADD COLUMN email_hash VARCHAR(64) NULL");
            }
            connection.setAutoCommit(false);
            try (Statement select = connection.createStatement();
                 ResultSet rows = select.executeQuery("SELECT id,email,email_hash FROM sys_user");
                 PreparedStatement update = connection.prepareStatement("UPDATE sys_user SET email=?,email_hash=? WHERE id=?")) {
                Set<String> hashes = new HashSet<>();
                while (rows.next()) {
                    String stored = rows.getString("email");
                    String email = encryption.isEncrypted(stored) ? encryption.decrypt(stored) : stored;
                    String hash = encryption.lookupHash(email);
                    if (hash != null && !hashes.add(hash)) throw new IllegalStateException("存在重复邮箱，请先处理重复账号后启动");
                    if (!encryption.isEncrypted(stored) || !java.util.Objects.equals(hash, rows.getString("email_hash"))) {
                        update.setString(1, encryption.encrypt(email));
                        update.setString(2, hash);
                        update.setLong(3, rows.getLong("id"));
                        update.executeUpdate();
                    }
                }
                connection.commit();
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
            boolean indexExists = false;
            try (ResultSet indexes = connection.getMetaData().getIndexInfo(connection.getCatalog(), null, table, false, false)) {
                while (indexes.next()) if ("uk_sys_user_email_hash".equalsIgnoreCase(indexes.getString("INDEX_NAME"))) indexExists = true;
            }
            if (!indexExists) try (Statement sql = connection.createStatement()) {
                sql.executeUpdate("CREATE UNIQUE INDEX uk_sys_user_email_hash ON sys_user(email_hash)");
            }
        }
    }
}
