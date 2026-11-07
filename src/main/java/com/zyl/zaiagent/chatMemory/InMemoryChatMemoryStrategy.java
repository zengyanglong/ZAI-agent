package com.zyl.zaiagent.chatMemory;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.stereotype.Component;

/**
 * 内存对话记忆策略
 * 进程内缓存，重启即失效
 */
@Component
public class InMemoryChatMemoryStrategy implements ChatMemoryStrategy {

    private final ChatMemory chatMemory = new InMemoryChatMemory();

    @Override
    public String type() {
        return TYPE_IN_MEMORY;
    }

    @Override
    public ChatMemory chatMemory() {
        return chatMemory;
    }

}
