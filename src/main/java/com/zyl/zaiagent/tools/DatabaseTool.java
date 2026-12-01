package com.zyl.zaiagent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DatabaseTool {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ========== 查询 (Read) ==========
    @Tool(description = "执行 SQL 查询语句并返回结果。仅允许执行 SELECT 查询，不能包含修改数据的操作")
    public String executeSelectQuery(@ToolParam(description = "要执行的 SELECT SQL 语句") String sql) {
        // 安全拦截：防止 AI 误操作执行删表跑路
        if (sql.toLowerCase().contains("drop") || sql.toLowerCase().contains("delete") || sql.toLowerCase().contains("update")) {
            return "安全拦截：该工具仅允许执行查询操作。";
        }
        try {
            List<Map<String, Object>> result = jdbcTemplate.queryForList(sql);
            if (result.isEmpty()) {
                return "查询执行成功，但没有找到符合条件的数据。";
            }
            return "查询结果: " + result.toString();
        } catch (Exception e) {
            return "SQL 执行失败: " + e.getMessage();
        }
    }

    // ========== 增加 (Create) ==========
    @Tool(description = "执行 INSERT 语句向数据库中插入数据")
    public String executeInsert(@ToolParam(description = "要执行的 INSERT SQL 语句") String sql) {
        try {
            int rows = jdbcTemplate.update(sql);
            return "执行成功，影响了 " + rows + " 行数据。";
        } catch (Exception e) {
            return "插入失败: " + e.getMessage();
        }
    }

    // ========== 修改 (Update) ==========
    @Tool(description = "执行 UPDATE 语句修改数据库中的数据。注意必须带有 WHERE 条件以防全表修改")
    public String executeUpdate(@ToolParam(description = "要执行的 UPDATE SQL 语句") String sql) {
        if (!sql.toLowerCase().contains("where")) {
            return "安全拦截：UPDATE 语句必须包含 WHERE 条件。";
        }
        try {
            int rows = jdbcTemplate.update(sql);
            return "执行成功，修改了 " + rows + " 行数据。";
        } catch (Exception e) {
            return "修改失败: " + e.getMessage();
        }
    }

    // ========== 删除 (Delete) ==========
    @Tool(description = "执行 DELETE 语句删除数据库中的数据。注意必须带有 WHERE 条件以防清空全表")
    public String executeDelete(@ToolParam(description = "要执行的 DELETE SQL 语句") String sql) {
        if (!sql.toLowerCase().contains("where")) {
            return "安全拦截：DELETE 语句必须包含 WHERE 条件，禁止清空全表。";
        }
        try {
            int rows = jdbcTemplate.update(sql);
            return "执行成功，删除了 " + rows + " 行数据。";
        } catch (Exception e) {
            return "删除失败: " + e.getMessage();
        }
    }
}