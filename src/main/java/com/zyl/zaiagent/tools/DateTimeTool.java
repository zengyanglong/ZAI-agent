package com.zyl.zaiagent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DateTimeTool {

    @Tool(description = "获取当前的日期和时间，如果需要知道今天星期几或几号，调用此工具")
    public String getCurrentDateTime() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss EEEE");
        return "当前时间是: " + now.format(formatter);
    }

    @Tool(description = "计算两个日期之间相差的天数。日期格式必须为 yyyy-MM-dd")
    public String calculateDaysBetween(
            @ToolParam(description = "开始日期，格式如 2023-01-01") String startDate,
            @ToolParam(description = "结束日期，格式如 2023-12-31") String endDate) {
        try {
            java.time.LocalDate start = java.time.LocalDate.parse(startDate);
            java.time.LocalDate end = java.time.LocalDate.parse(endDate);
            long days = java.time.temporal.ChronoUnit.DAYS.between(start, end);
            return startDate + " 和 " + endDate + " 之间相差 " + days + " 天。";
        } catch (Exception e) {
            return "日期格式错误，请使用 yyyy-MM-dd 格式。";
        }
    }
}