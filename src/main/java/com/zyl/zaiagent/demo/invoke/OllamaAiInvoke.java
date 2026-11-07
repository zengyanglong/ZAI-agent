package com.zyl.zaiagent.demo.invoke;


import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

//@Component
public class OllamaAiInvoke implements CommandLineRunner {

    @Resource
    private  ChatModel ollamaChatModel;


    public String simpleChat() {

        return ollamaChatModel.call(new Prompt("You are a helpful assistant.")).getResult().getOutput().getText();
    }
    @Override
    public void run(String... args) throws Exception {
        System.out.println(ollamaChatModel.call(new Prompt("你好，我是程序员龙")).getResult().getOutput().getText());
    }
}
