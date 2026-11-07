package com.zyl.zaiagent.demo.invoke;

import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.CommandLineRunner;

//@Component
public class SpringAIAiInvoke implements CommandLineRunner {
    @Resource
    private ChatModel chatModel;

    @Override
    public void run(String... args) throws Exception {
        String call = chatModel.call("帮我整理一遍恋爱笔记");
        System.out.println(call);
    }
}
