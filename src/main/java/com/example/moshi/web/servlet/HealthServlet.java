package com.example.moshi.web.servlet;

import com.example.moshi.util.DBUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@WebServlet(name = "health", urlPatterns = "/health", loadOnStartup = 1)
public class HealthServlet extends HttpServlet {

    /**
     * 核心业务表探测语句。表名是代码里的固定常量、不来自外部输入，所以可以直接写在 SQL 里；
     * 用 LIMIT 1 只取一行，避免 COUNT(*) 在大表上做全表扫描。
     */
    private static final String[] CORE_TABLE_PROBES = {
            "SELECT 1 FROM t_user LIMIT 1",
            "SELECT 1 FROM t_question LIMIT 1",
            "SELECT 1 FROM t_score LIMIT 1",
            "SELECT 1 FROM t_task LIMIT 1",
            "SELECT 1 FROM t_user_task LIMIT 1",
            "SELECT 1 FROM t_asset LIMIT 1"
    };

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean databaseUp;
        try (Connection connection = DBUtil.getConnection()) {
            databaseUp = connection.isValid(2) && coreTablesReadable(connection);
        } catch (SQLException | RuntimeException | LinkageError ex) {
            databaseUp = false;
        }
        resp.setStatus(databaseUp ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(databaseUp
                ? "{\"status\":\"UP\",\"db\":\"UP\",\"version\":\"1.0.0\"}"
                : "{\"status\":\"DOWN\",\"db\":\"DOWN\",\"version\":\"1.0.0\"}");
    }

    /**
     * 逐张核心业务表执行一次轻量查询：任何一张不可读（表不存在、账号无权限、连接中断）
     * 都视为数据库未就绪，由调用方按 503 + db=DOWN 返回。
     */
    static boolean coreTablesReadable(Connection connection) {
        for (String sql : CORE_TABLE_PROBES) {
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet ignored = statement.executeQuery()) {
                ignored.next();
            } catch (SQLException ex) {
                return false;
            }
        }
        return true;
    }
}
