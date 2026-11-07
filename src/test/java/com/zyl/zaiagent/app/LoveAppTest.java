package com.zyl.zaiagent.app;

import cn.hutool.core.lang.UUID;
import com.zyl.zaiagent.chatMemory.ChatMemoryStrategy;
import com.zyl.zaiagent.chatMemory.FileBashChatMemory;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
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
    void reportChat() {
        String id = UUID.randomUUID().toString();
        LoveApp.ReportChat result = loveApp.reportChat("毛泽东是谁", id);
        assertNotNull(result);

    }
}