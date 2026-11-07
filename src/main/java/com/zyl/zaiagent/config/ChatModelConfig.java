package com.zyl.zaiagent.config;

import com.zyl.zaiagent.service.CustomQwenChatModel;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * ChatModel配置类
 */

@Configuration
public class ChatModelConfig {

    /**
     * 自定义QwenChatModel
     *
     * @param baseUrl 基础URL
     * @param apiKey API密钥
     * @param model 模型名称
     * @return ChatModel
     */
    @Bean

    public ChatModel customQwenChatModel(
            @Value("${custom.qwen.base-url}") String baseUrl,
            @Value("${custom.qwen.api-key}") String apiKey,
            @Value("${custom.qwen.model}") String model) {
        return new CustomQwenChatModel(baseUrl, apiKey, model);
    }
}