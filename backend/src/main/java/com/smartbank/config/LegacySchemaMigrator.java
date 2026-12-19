package com.smartbank.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Self-healing startup migrator that upgrades legacy MySQL schemas (pre-inheritance tables)
 * before Hibernate initializes the EntityManagerFactory.
 */
@Component("legacySchemaMigrator")
public class LegacySchemaMigrator {

    private static final Logger log = LoggerFactory.getLogger(LegacySchemaMigrator.class);
    private final ObjectProvider<DataSource> dataSourceProvider;

    public LegacySchemaMigrator(ObjectProvider<DataSource> dataSourceProvider) {
        this.dataSourceProvider = dataSourceProvider;
    }

    @Configuration
    static class EntityManagerOrderingConfig {
        @Bean
        static BeanFactoryPostProcessor entityManagerDependsOnSchemaMigrator() {
            return (ConfigurableListableBeanFactory beanFactory) -> {
                if (beanFactory.containsBeanDefinition("entityManagerFactory")) {
                    BeanDefinition emf = beanFactory.getBeanDefinition("entityManagerFactory");
                    String[] existing = emf.getDependsOn();
                    List<String> deps = existing != null ? new ArrayList<>(Arrays.asList(existing)) : new ArrayList<>();
                    if (!deps.contains("legacySchemaMigrator")) {
                        deps.add("legacySchemaMigrator");
                        emf.setDependsOn(deps.toArray(String[]::new));
                    }
                }
            };
        }
    }

    @PostConstruct
    public void migrateIfNeeded() {
        DataSource dataSource = dataSourceProvider.getIfAvailable();
        if (dataSource == null) {
            return;
        }
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            if (product == null || !product.toLowerCase().contains("mysql")) {
                return;
            }
            if (!tableExists(conn, "users")) {
                return;
            }

            boolean hasLegacyCustomers = columnExists(conn, "customers", "full_name")
                    && columnExists(conn, "customers", "id");
            boolean hasLegacyAdminUsers = columnExists(conn, "admin_users", "employee_id")
                    && columnExists(conn, "admin_users", "id");
            boolean hasBlankUserTypes = columnExists(conn, "users", "user_type")
                    && hasRows(conn, "SELECT 1 FROM users WHERE user_type IS NULL OR user_type = '' LIMIT 1");
            boolean hasBlankTxnKind = columnExists(conn, "transactions", "txn_kind")
                    && hasRows(conn, "SELECT 1 FROM transactions WHERE txn_kind IS NULL OR txn_kind = '' LIMIT 1");

            if (!hasLegacyCustomers && !hasLegacyAdminUsers && !hasBlankUserTypes && !hasBlankTxnKind) {
                return;
            }

            log.info("Detected legacy MySQL schema/data; running automatic pre-Hibernate migration...");
            conn.setAutoCommit(false);
            try (Statement st = conn.createStatement()) {
                st.execute("SET FOREIGN_KEY_CHECKS = 0");

                if (hasLegacyCustomers && columnExists(conn, "users", "user_type")) {
                    st.executeUpdate("""
                            UPDATE users u
                            JOIN customers c ON c.user_id = u.id
                            SET u.user_type = 'CUSTOMER',
                                u.full_name = CASE WHEN u.full_name IS NULL OR u.full_name = '' THEN c.full_name ELSE u.full_name END
                            WHERE u.user_type IS NULL OR u.user_type = '' OR u.full_name IS NULL OR u.full_name = ''
                            """);
                }
                if (hasLegacyAdminUsers && columnExists(conn, "users", "user_type")) {
                    st.executeUpdate("""
                            UPDATE users u
                            JOIN admin_users a ON a.user_id = u.id
                            SET u.user_type = 'ADMIN',
                                u.full_name = CASE WHEN u.full_name IS NULL OR u.full_name = '' THEN a.full_name ELSE u.full_name END
                            WHERE u.user_type IS NULL OR u.user_type = '' OR u.full_name IS NULL OR u.full_name = ''
                            """);
                }

                if (columnExists(conn, "users", "user_type")) {
                    st.executeUpdate("""
                            UPDATE users
                            SET user_type = CASE WHEN role = 'ADMIN' THEN 'ADMIN' WHEN role = 'EMPLOYEE' THEN 'EMPLOYEE' ELSE 'CUSTOMER' END
                            WHERE user_type IS NULL OR user_type = ''
                            """);
                }

                if (hasLegacyAdminUsers && tableExists(conn, "employees")) {
                    st.executeUpdate("""
                            INSERT INTO employees (user_id, employee_id, department, designation, branch_code, hire_date)
                            SELECT a.user_id, a.employee_id, a.department, a.designation, 'SMRT0001001', DATE(a.created_at)
                            FROM admin_users a
                            WHERE NOT EXISTS (SELECT 1 FROM employees e WHERE e.user_id = a.user_id)
                            """);

                    dropForeignKeysForTable(conn, st, "admin_users");
                    st.execute("ALTER TABLE admin_users MODIFY COLUMN id BIGINT NOT NULL");
                    st.execute("""
                            ALTER TABLE admin_users
                            DROP PRIMARY KEY,
                            DROP COLUMN id,
                            DROP COLUMN employee_id,
                            DROP COLUMN full_name,
                            DROP COLUMN department,
                            DROP COLUMN designation,
                            ADD PRIMARY KEY (user_id)
                            """);
                    dropOptionalColumns(conn, st, "admin_users", "created_at", "updated_at");
                    dropIndexIfExists(conn, st, "admin_users", "user_id");
                    dropIndexIfExists(conn, st, "admin_users", "employee_id");
                    st.execute("""
                            ALTER TABLE admin_users
                            ADD CONSTRAINT fk_admin_users_employee FOREIGN KEY (user_id) REFERENCES employees (user_id) ON DELETE CASCADE
                            """);
                }

                if (hasLegacyCustomers) {
                    st.executeUpdate("UPDATE bank_accounts ba JOIN customers c ON ba.customer_id = c.id SET ba.customer_id = c.user_id");
                    if (tableExists(conn, "beneficiaries")) {
                        st.executeUpdate("UPDATE beneficiaries bf JOIN customers c ON bf.customer_id = c.id SET bf.customer_id = c.user_id");
                    }
                    if (tableExists(conn, "support_tickets")) {
                        st.executeUpdate("UPDATE support_tickets st JOIN customers c ON st.customer_id = c.id SET st.customer_id = c.user_id");
                    }

                    dropForeignKeysReferencing(conn, st, "customers");
                    dropForeignKeysForTable(conn, st, "customers", "user_id");
                    st.execute("ALTER TABLE customers MODIFY COLUMN id BIGINT NOT NULL");
                    st.execute("""
                            ALTER TABLE customers
                            DROP PRIMARY KEY,
                            DROP COLUMN id,
                            DROP COLUMN full_name,
                            ADD PRIMARY KEY (user_id)
                            """);
                    dropOptionalColumns(conn, st, "customers", "created_at", "updated_at");
                    dropIndexIfExists(conn, st, "customers", "user_id");
                    st.execute("ALTER TABLE customers ADD CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE");
                    st.execute("ALTER TABLE bank_accounts ADD CONSTRAINT fk_accounts_customer FOREIGN KEY (customer_id) REFERENCES customers (user_id) ON DELETE CASCADE");
                    if (tableExists(conn, "beneficiaries")) {
                        st.execute("ALTER TABLE beneficiaries ADD CONSTRAINT fk_beneficiaries_customer FOREIGN KEY (customer_id) REFERENCES customers (user_id) ON DELETE CASCADE");
                    }
                    if (tableExists(conn, "support_tickets")) {
                        st.execute("ALTER TABLE support_tickets ADD CONSTRAINT fk_support_customer FOREIGN KEY (customer_id) REFERENCES customers (user_id) ON DELETE CASCADE");
                    }
                }

                if (hasBlankTxnKind) {
                    st.executeUpdate("""
                            UPDATE transactions
                            SET txn_kind = CASE
                                WHEN transaction_type = 'DEPOSIT' THEN 'DEPOSIT'
                                WHEN transaction_type = 'WITHDRAWAL' THEN 'WITHDRAWAL'
                                ELSE 'TRANSFER'
                            END
                            WHERE txn_kind IS NULL OR txn_kind = ''
                            """);
                }

                st.execute("SET FOREIGN_KEY_CHECKS = 1");
                conn.commit();
                log.info("Legacy MySQL schema migration completed successfully.");
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (Exception ex) {
            log.warn("Pre-Hibernate schema migration skipped or failed: {}", ex.getMessage());
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws SQLException {
        String sql = "SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean columnExists(Connection conn, String tableName, String columnName) throws SQLException {
        String sql = "SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean hasRows(Connection conn, String query) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(query)) {
            return rs.next();
        }
    }

    private void dropOptionalColumns(Connection conn, Statement st, String table, String... columns) throws SQLException {
        for (String col : columns) {
            if (columnExists(conn, table, col)) {
                st.execute("ALTER TABLE " + table + " DROP COLUMN " + col);
            }
        }
    }

    private void dropIndexIfExists(Connection conn, Statement st, String table, String indexName) throws SQLException {
        String sql = "SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND INDEX_NAME = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, indexName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    st.execute("ALTER TABLE " + table + " DROP INDEX `" + indexName + "`");
                }
            }
        }
    }

    private void dropForeignKeysForTable(Connection conn, Statement st, String table, String... onlyColumns) throws SQLException {
        String sql = "SELECT CONSTRAINT_NAME, COLUMN_NAME FROM information_schema.KEY_COLUMN_USAGE "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND REFERENCED_TABLE_NAME IS NOT NULL";
        List<String> colFilter = Arrays.asList(onlyColumns);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String fkName = rs.getString("CONSTRAINT_NAME");
                    String colName = rs.getString("COLUMN_NAME");
                    if (colFilter.isEmpty() || colFilter.contains(colName)) {
                        st.execute("ALTER TABLE " + table + " DROP FOREIGN KEY `" + fkName + "`");
                    }
                }
            }
        }
    }

    private void dropForeignKeysReferencing(Connection conn, Statement st, String referencedTable) throws SQLException {
        String sql = "SELECT TABLE_NAME, CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE "
                + "WHERE TABLE_SCHEMA = DATABASE() AND REFERENCED_TABLE_SCHEMA = DATABASE() AND REFERENCED_TABLE_NAME = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, referencedTable);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    st.execute("ALTER TABLE `" + rs.getString("TABLE_NAME") + "` DROP FOREIGN KEY `" + rs.getString("CONSTRAINT_NAME") + "`");
                }
            }
        }
    }
}
