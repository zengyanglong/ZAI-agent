package com.zyl.zaiagent.service;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

public class CustomQwenChatModel implements ChatModel {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public CustomQwenChatModel(
            @Value("${custom.qwen.base-url}") String baseUrl,
            @Value("${custom.qwen.api-key}") String apiKey,
            @Value("${custom.qwen.model}") String model) {

        this.apiKey = apiKey;
        this.model = model;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        List<Message> messages = prompt.getInstructions();

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", messages.stream()
                        .map(m -> Map.of(
                                "role", m.getMessageType().name().toLowerCase(),
                                "content", m.getText()
                        ))
                        .toList()
        );

        // 这里要改成对方真实的返回类型
        Map<String, Object> resp = restClient.post()
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});

        String text = extractText(resp);

        AssistantMessage assistantMessage = new AssistantMessage(text);
        Generation generation = new Generation(assistantMessage);

        ChatResponseMetadata metadata = ChatResponseMetadata.builder()
                .model(model)
                .build();

        return new ChatResponse(List.of(generation), metadata);
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        // 如果对方不支持流式，可以先抛 UnsupportedOperationException
        throw new UnsupportedOperationException("暂未支持流式");
    }

    private String extractText(Map<String, Object> resp) {
        if (resp == null) {
            return "";
        }
        // OpenAI 兼容模式返回结构：choices[0].message.content
        if (resp.get("choices") instanceof List<?> choices && !choices.isEmpty()) {
            if (choices.get(0) instanceof Map<?, ?> choice
                    && choice.get("message") instanceof Map<?, ?> message
                    && message.get("content") != null) {
                return message.get("content").toString();
            }
        }
        // DashScope 原生返回结构：output.text
        if (resp.get("output") instanceof Map<?, ?> output && output.get("text") != null) {
            return output.get("text").toString();
        }
        return "";
    }
}