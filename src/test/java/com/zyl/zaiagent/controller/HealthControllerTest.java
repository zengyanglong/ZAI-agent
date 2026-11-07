package com.zyl.zaiagent.controller;

import com.zyl.zaiagent.service.CustomQwenChatModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class HealthControllerTest {

    @Mock
    private CustomQwenChatModel customQwenChatModel;

    private HealthController healthController;

    @BeforeEach
    void setUp() {
        healthController = new HealthController();
        ReflectionTestUtils.setField(healthController, "customQwenChatModel", customQwenChatModel);
    }

    @Test
    @DisplayName("健康检查接口应返回 ok")
    void healthCheckShouldReturnOk() {
        String result = healthController.healthCheck();

        assertThat(result).isEqualTo("ok");
    }

    @Test
    @DisplayName("chatTest 应通过 ChatClient 调用模型并返回应答内容")
    void chatTestShouldReturnModelContent() {
        // 打桩 ChatClient 最终会调用的 ChatModel#call(Prompt)，否则 mock 返回 null 会 NPE
        ChatResponse chatResponse = new ChatResponse(
                List.of(new Generation(new AssistantMessage("你好，我是通义千问"))));
        given(customQwenChatModel.call(ArgumentMatchers.any(Prompt.class))).willReturn(chatResponse);

        String result = healthController.chatTest();

        assertThat(result).isEqualTo("你好，我是通义千问");
    }
}
