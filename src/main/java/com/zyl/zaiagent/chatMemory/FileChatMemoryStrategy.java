package com.zyl.zaiagent.chatMemory;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Component;

/**
 * 文件对话记忆策略
 * 复用 Spring 管理的 FileBashChatMemory 单例，按目录持久化对话
 */
@Component
public class FileChatMemoryStrategy implements ChatMemoryStrategy {

    private final ChatMemory chatMemory;

    public FileChatMemoryStrategy(FileBashChatMemory fileBashChatMemory) {
        this.chatMemory = fileBashChatMemory;
    }

    @Override
    public String type() {
        return TYPE_FILE;
    }

    @Override
    public ChatMemory chatMemory() {
        return chatMemory;
    }

}
