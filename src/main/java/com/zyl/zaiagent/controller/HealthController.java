package com.zyl.zaiagent.controller;

import com.zyl.zaiagent.advisor.MyLoggerAdvisor;
import com.zyl.zaiagent.service.CustomQwenChatModel;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/health")
public class HealthController {


    @Resource
    private CustomQwenChatModel customQwenChatModel;

    @GetMapping
    public String healthCheck() {
        return "ok";
    }

    record ChatRequest(String message) {
    }

    @GetMapping("/chat")
    public String chatTest() {
        //1、基础调用
        ChatResponse call = customQwenChatModel.call(new Prompt("你好,你会什么？"));

        //2、ChatClient调用
        ChatClient.builder(customQwenChatModel)
                .defaultSystem("你是一名恋爱助手专家")//默认系统提示词
                .build();
        // 创建一个内存对话记忆
        InMemoryChatMemory chatMemory = new InMemoryChatMemory();
        //创建者模式，创建一个ChatClient，或者构造器模式
        ChatClient chatClient = ChatClient
                .builder(customQwenChatModel)
                .defaultAdvisors(
                        new MessageChatMemoryAdvisor(chatMemory)//对话记忆
                        ,new MyLoggerAdvisor()
//                        new QuestionAnswerAdvisor(VectorStore)//向量存储
                )

                .build();
        //指定id
        chatClient.prompt().advisors(advisorSpec -> {
            advisorSpec.param("chat_memory_convacation_id", "1234567890");
            advisorSpec.param("chat_memory_convacation_size", "10");
        }).call().content();
        //3、返回结果
        chatClient.prompt().user("你是").call().entity(ChatRequest.class);
        chatClient.prompt().user("你是").call().entity(new ParameterizedTypeReference<ChatRequest>() {});
        Flux<ChatResponse> fl = chatClient.prompt().user("你是").stream().chatResponse();

        return chatClient.prompt()
                .user("你好,你会什么？")
                .call()
                .content();
    }
}
