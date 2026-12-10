package com.zyl.zaiagent.app;

import cn.hutool.core.lang.UUID;
import com.zyl.zaiagent.chatMemory.ChatMemoryStrategy;
import com.zyl.zaiagent.chatMemory.FileBashChatMemory;
import com.zyl.zaiagent.chatMemory.MySqlChatMemory;
import com.zyl.zaiagent.tools.*;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Slf4j
class LoveAppTest {


    @Resource
    private LoveApp loveApp;


    @Resource
    private FileBashChatMemory fileBashChatMemory;

    @Resource
    private MySqlChatMemory mySqlChatMemory;

    @Test
    void chat() {
        String id = UUID.randomUUID().toString();
        String result = loveApp.chat("我是小龙，你是谁", id);
        assertNotNull(result);

        result = loveApp.chat("我是谁", id);
        assertNotNull(result);

        result = loveApp.chat("毛泽东是谁", id);
        assertNotNull(result);
    }
    @Test
    void chatForFile() {
        String id = UUID.randomUUID().toString();
        String result = loveApp.chat("帮我生成聊天的报告，我打算谈恋爱", id, ChatMemoryStrategy.TYPE_FILE, 100);
        assertNotNull(result);
        //读文件
        List<Message> messages = fileBashChatMemory.get(id, 100);
        log.info("messages: {}", messages);
    }

    @Test
    void chatForMysql() {
        String id = UUID.randomUUID().toString();
        String result = loveApp.chat("帮我生成聊天的报告，我打算谈恋爱", id, ChatMemoryStrategy.TYPE_MYSQL, 100);
        assertNotNull(result);
        loveApp.chat("我现在失恋了，要怎么办？",id, ChatMemoryStrategy.TYPE_MYSQL, 100);
        //读数据
        List<Message> messages = mySqlChatMemory.get(id, 100);
        log.info("messages: {}", messages);
    }

    @Test
    void reportChat() {
        String id = UUID.randomUUID().toString();
        LoveApp.ReportChat result = loveApp.reportChat("毛泽东是谁", id);
        assertNotNull(result);

    }

    @Test
    void doChatWithRag() {
        String chatId = UUID.randomUUID().toString();
        String message = "我已经结婚了，但是婚后关系不太亲密，怎么办？";
        String answer =  loveApp.chat(message, chatId);
        Assertions.assertNotNull(answer);
    }


    @Test
    public void testReadFile() {
        FileOperationTool tool = new FileOperationTool();
        String fileName = "编程导航.txt";
        String result = tool.readFile(fileName);
        assertNotNull(result);
    }

    @Test
    public void testWriteFile() {
        FileOperationTool tool = new FileOperationTool();
        String fileName = "编程导航.txt";
        String content = "https://www.codefather.cn 程序员编程学习交流社区";
        String result = tool.writeFile(fileName, content);
        assertNotNull(result);
    }

    @Value("${search-api.api-key}")
    private String searchApiKey;

    @Test
    public void testSearchWeb() {
        WebSearchTool tool = new WebSearchTool(searchApiKey);
        String query = "程序员鱼皮编程导航 codefather.cn";
        String result = tool.searchWeb(query);
        assertNotNull(result);
    }

    @Test
    public void testScrapWeb() {
        WebScrapingTool tool = new WebScrapingTool();
        String query = "http://codefather.cn";
        String result = tool.scrapeWebPage(query);
        assertNotNull(result);
    }

    @Test
    public void testDownloadResource() {
        ResourceDownloadTool tool = new ResourceDownloadTool();
        String url = "https://www.codefather.cn/logo.png";
        String fileName = "logo.png";
        String result = tool.downloadResource(url, fileName);
        assertNotNull(result);
    }

    @Test
    public void testGeneratePDF() {
        PDFGenerationTool tool = new PDFGenerationTool();
        String fileName = "编程导航原创项目.pdf";
        String content = "编程导航原创项目 https://www.codefather.cn";
        String result = tool.generatePDF(fileName, content);
        assertNotNull(result);
    }

    @Test
    public void testGenerateEmail() {
        testMessage("给我对象123456789@qq.com发送一封邮箱，告诉她我爱她，要她上号打游戏");
    }

    
    @Test
    void doChatWithTools() {
        // 测试联网搜索问题的答案
        testMessage("周末想带女朋友去南昌约会，直接推荐几个适合情侣的小众打卡地，去网上搜索");

//        // 测试网页抓取：恋爱案例分析
//        testMessage("最近和对象吵架了，看看编程导航网站（codefather.cn）的其他情侣是怎么解决矛盾的？");
//
//        // 测试资源下载：图片下载
//        testMessage("直接下载一张适合做手机壁纸的星空情侣图片为文件");
//
//        // 测试终端操作：执行代码
//        testMessage("执行 Python3 脚本来生成数据分析报告");
//
//        // 测试文件操作：保存用户档案
//        testMessage("保存我的恋爱档案为文件");
//
//        // 测试 PDF 生成
//        testMessage("生成一份‘七夕约会计划’PDF，包含餐厅预订、活动流程和礼物清单");
    }

    private void testMessage(String message) {
        String chatId = UUID.randomUUID().toString();
        String answer = loveApp.chat(message, chatId);
        Assertions.assertNotNull(answer);
    }

    @Test
    void doChatWithMcp() {
        String chatId = UUID.randomUUID().toString();
//        String answer = loveApp.doChatWithMcp("周末想带女朋友去南昌奥体中心地铁站附近约会，直接推荐几个适合情侣的小众打卡地，去网上搜索", ChatMemoryStrategy.TYPE_MYSQL, chatId);
//        Assertions.assertNotNull(answer);
        // 测试图片搜索 MCP
        String message = "帮我搜索一些哄另一半开心的图片，并且发送给我对象，她的邮箱是@qq.com,我要图片可以直接展示";
        String answer =  loveApp.doChatWithMcp(message, ChatMemoryStrategy.TYPE_MYSQL, chatId);
        Assertions.assertNotNull(answer);
    }

}