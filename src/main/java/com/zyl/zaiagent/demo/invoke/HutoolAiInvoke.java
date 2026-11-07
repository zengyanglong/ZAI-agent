package com.zyl.zaiagent.demo.invoke;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

import java.util.Scanner;

public class HutoolAiInvoke {

    private static final String API_URL = "https://llm-tz9djzx7su2hzt9o.cn-beijing.maas.aliyuncs.com/compatible-mode/v1/chat/completions";
    private static final String API_KEY = "自己的密钥";
    private static final String MODEL = "qwen-max";

    public static String chatWithAi(String userMessage) {
        JSONObject requestBody = new JSONObject();
        requestBody.set("model", MODEL);
        requestBody.set("stream", false);
        requestBody.set("enable_thinking", true);

        JSONArray messages = new JSONArray();
        JSONObject message = new JSONObject();
        message.set("role", "user");
        message.set("content", userMessage);
        messages.add(message);

        requestBody.set("messages", messages);

        HttpResponse response = HttpRequest.post(API_URL)
                .header("Authorization", "Bearer " + API_KEY)
                .header("Content-Type", "application/json")
                .body(requestBody.toString())
                .timeout(30000)
                .execute();

        if (response.isOk()) {
            String body = response.body();
            JSONObject result = JSONUtil.parseObj(body);
            JSONArray choices = result.getJSONArray("choices");
            if (choices != null && !choices.isEmpty()) {
                JSONObject choice = choices.getJSONObject(0);
                JSONObject messageObj = choice.getJSONObject("message");
                return messageObj.getStr("content");
            }
        }

        return "请求失败: " + response.getStatus() + " - " + response.body();
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("==================== Hutool AI 对话测试 ====================");
        System.out.println("输入 'exit' 退出程序");
        System.out.println();

        while (true) {
            System.out.print("您: ");
            String input = scanner.nextLine().trim();

            if ("exit".equalsIgnoreCase(input)) {
                System.out.println("再见！");
                break;
            }

            if (input.isEmpty()) {
                continue;
            }

            try {
                String response = chatWithAi(input);
                System.out.println("AI: " + response);
            } catch (Exception e) {
                System.err.println("发生错误: " + e.getMessage());
                e.printStackTrace();
            }

            System.out.println();
        }

        scanner.close();
    }
}
