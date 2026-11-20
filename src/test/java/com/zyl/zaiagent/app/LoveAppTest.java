package com.zyl.zaiagent.app;

import cn.hutool.core.lang.UUID;
import com.zyl.zaiagent.chatMemory.ChatMemoryStrategy;
import com.zyl.zaiagent.chatMemory.FileBashChatMemory;
import com.zyl.zaiagent.chatMemory.MySqlChatMemory;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.Message;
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

}