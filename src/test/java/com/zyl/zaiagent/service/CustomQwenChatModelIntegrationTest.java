package com.zyl.zaiagent.service;

import com.zyl.zaiagent.ZAiAgentApplication;
import com.zyl.zaiagent.controller.HealthController;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 真实调用百炼 OpenAI 兼容端点的集成测试。
 * 用于验证 CustomQwenChatModel#extractText 修复后能正确解析 choices[0].message.content。
 * <p>
 * 标记为 integration，需要网络可达且 application.yaml 中的 custom.qwen.* 配置有效。
 */
@Tag("integration")
@SpringBootTest(classes = ZAiAgentApplication.class)
class CustomQwenChatModelIntegrationTest {

    @Resource
    private CustomQwenChatModel customQwenChatModel;

    @Resource
    private HealthController healthController;

    @Test
    @DisplayName("真实调用模型应返回非空应答")
    void callShouldReturnNonBlankContent() {
        Prompt prompt = new Prompt(new UserMessage("你好，你会什么，是什么模型"));

        ChatResponse response = customQwenChatModel.call(prompt);

        assertThat(response).isNotNull();
        assertThat(response.getResults()).isNotEmpty();

        String text = response.getResult().getOutput().getText();
        System.out.println("[集成测试] 模型返回：" + text);
        // extractText 修复前这里会是空串
        assertThat(text).isNotBlank();
        System.out.println(healthController.chatTest());
    }
}
