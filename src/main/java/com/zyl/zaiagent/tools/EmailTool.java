package com.zyl.zaiagent.tools;

import jakarta.mail.internet.MimeMessage;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.URL;

@Component
public class EmailTool {

    @Autowired
    private JavaMailSender mailSender;

    @Tool(description = "给指定的邮箱地址发送一封包含图片的 HTML 邮件。可以同时发送文字和图片。")
    public String sendImageEmail(
            @ToolParam(description = "收件人的邮箱地址，例如 xxx@qq.com") String toEmail,
            @ToolParam(description = "邮件的主题/标题") String subject,
            @ToolParam(description = "邮件的文字正文内容") String content,
            @ToolParam(description = "要展示在邮件里的图片网络链接（URL），如果没有图片传空字符串") String imageUrl) {
        try {
            // 1. 创建支持 HTML 和附件的 MimeMessage
            MimeMessage message = mailSender.createMimeMessage();
            // true 表示开启 multipart 模式（支持附件/内嵌资源）
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom("2116779924@qq.com");
            helper.setTo(toEmail);
            helper.setSubject(subject);

            // 2. 构建 HTML 正文
            StringBuilder htmlContent = new StringBuilder();
            htmlContent.append("<html><body>");

            // 填充文字内容，把换行符替换成 HTML 的 <br>
            if (content != null && !content.isEmpty()) {
                htmlContent.append("<p>").append(content.replace("\n", "<br>")).append("</p>");
            }

            // 3. 如果有图片链接，下载图片并作为内嵌资源加入
            if (imageUrl != null && !imageUrl.trim().isEmpty()) {
                try {
                    // 从网络下载图片字节流
                    URL url = new URL(imageUrl);
                    try (InputStream is = url.openStream()) {
                        byte[] imageBytes = is.readAllBytes();

                        // 生成一个唯一的内容ID (CID)
                        String contentId = "embeddedImage";

                        // 将图片作为内嵌资源加入
                        // 注意：这里简单假设下载的图片是 jpeg 格式，如果百度图片返回的是 gif/png，最好根据 url 后缀或流类型动态判断 contentType
                        helper.addInline(contentId, new ByteArrayResource(imageBytes), "image/jpeg");

                        // 在 HTML 正文中通过 cid: 引用这张图片
                        htmlContent.append("<br><img src='cid:").append(contentId).append("' style='max-width: 100%;' />");
                    }
                } catch (Exception e) {
                    // 图片下载失败时，兜底处理：直接在正文里显示原链接
                    htmlContent.append("<br><p>图片加载失败，原图链接：<a href='").append(imageUrl).append("'>").append(imageUrl).append("</a></p>");
                }
            }

            htmlContent.append("</body></html>");

            // 4. 设置 HTML 正文，第二个参数 true 表示内容是 HTML
            helper.setText(htmlContent.toString(), true);

            // 5. 发送
            mailSender.send(message);
            return "包含图片的邮件已成功发送至: " + toEmail;

        } catch (Exception e) {
            return "邮件发送失败，错误原因: " + e.getMessage();
        }
    }
}