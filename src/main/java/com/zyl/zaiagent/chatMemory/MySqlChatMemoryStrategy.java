package com.zyl.zaiagent.chatMemory;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Component;

/**
 * mysql对话记忆策略
 * 复用 Spring 管理的 MySqlChatMemoryStrategy 单例，按目录持久化对话
 */
@Component
public class MySqlChatMemoryStrategy implements ChatMemoryStrategy {

    private final ChatMemory chatMemory;

    public MySqlChatMemoryStrategy(MySqlChatMemory mySqlChatMemory) {
        this.chatMemory = mySqlChatMemory;
    }

    @Override
    public String type() {
        return TYPE_MYSQL;
    }

    @Override
    public ChatMemory chatMemory() {
        return chatMemory;
    }

}
