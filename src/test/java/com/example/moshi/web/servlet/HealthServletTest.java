package com.example.moshi.web.servlet;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * /health 的核心业务表探测回归测试（TC-33、TC-34）。
 *
 * <p>建表用独立的 H2 内存库，不复用 TestDatabase 的共享库，避免「删表」影响其它测试类。
 */
class HealthServletTest {

    private static final String[] CORE_TABLES = {
            "t_user", "t_question", "t_score", "t_task", "t_user_task", "t_asset"
    };

    private static Connection newDatabase() throws SQLException {
        return DriverManager.getConnection(
                "jdbc:h2:mem:health-" + UUID.randomUUID() + ";MODE=MySQL", "sa", "sa");
    }

    private static void createTables(Connection connection, String... tables) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            for (String table : tables) {
                statement.execute("CREATE TABLE " + table + " (id BIGINT PRIMARY KEY)");
            }
        }
    }

    @Test
    void acceptsDatabaseWithAllCoreTables() throws SQLException {
        try (Connection connection = newDatabase()) {
            createTables(connection, CORE_TABLES);
            assertTrue(HealthServlet.coreTablesReadable(connection),
                    "6 张核心业务表都可读时应判定为就绪（HTTP 200 + db=UP）");
        }
    }

    @Test
    void rejectsDatabaseMissingCoreTable() throws SQLException {
        try (Connection connection = newDatabase()) {
            createTables(connection, "t_user", "t_question", "t_score", "t_task", "t_user_task");
            assertFalse(HealthServlet.coreTablesReadable(connection),
                    "缺少 t_asset 时应判定为未就绪（HTTP 503 + db=DOWN）");
        }
    }
}
