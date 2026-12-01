package com.zyl.zaiagent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component // 必须交给 Spring 管理，因为要用到 JavaMailSender
public class EmailTool {

    @Autowired
    private JavaMailSender mailSender;

    @Tool(description = "给指定的邮箱地址发送一封纯文本邮件")
    public String sendEmail(
            @ToolParam(description = "收件人的邮箱地址，例如 xxx@qq.com") String toEmail,
            @ToolParam(description = "邮件的主题/标题") String subject,
            @ToolParam(description = "邮件的正文内容") String content) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            // 发件人（需在 application.yml 中配置 spring.mail.username，且与这里一致）
            message.setFrom("2116779924@qq.com");
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(content);
            
            mailSender.send(message);
            return "邮件已成功发送至: " + toEmail;
        } catch (Exception e) {
            return "邮件发送失败，错误原因: " + e.getMessage();
        }
    }
}