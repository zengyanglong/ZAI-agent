package com.zyl.zaiagent.chatMemory;

import org.springframework.ai.chat.memory.ChatMemory;

/**
 * 对话记忆策略接口
 * 每种实现提供一个记忆后端（内存 / 文件 / 未来的 Redis 等），并以 type() 作为路由标识。
 * 所有策略实现都注册为 Bean，上层按 type 参数选择，支持多种实现共存、按调用切换。
 */
public interface ChatMemoryStrategy {

    /** 内存记忆 */
    String TYPE_IN_MEMORY = "in-memory";

    /** 文件记忆 */
    String TYPE_FILE = "file";

    /** mysql记忆 */
    String TYPE_MYSQL = "mysql";

    /**
     * 策略类型标识，作为注册表的 key
     */
    String type();

    /**
     * 提供对话记忆实例
     */
    ChatMemory chatMemory();

}
