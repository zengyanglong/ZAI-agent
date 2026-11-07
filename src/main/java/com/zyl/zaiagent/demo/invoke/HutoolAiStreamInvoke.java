package com.zyl.zaiagent.demo.invoke;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class HutoolAiStreamInvoke {

    private static final String API_URL = "https://llm-tz9djzx7su2hzt9o.cn-beijing.maas.aliyuncs.com/compatible-mode/v1/chat/completions";
    private static final String API_KEY = "自己的密钥";
    private static final String MODEL = "qwen-max";

    public static void chatStreamWithAi(String userMessage) {
        JSONObject requestBody = new JSONObject();
        requestBody.set("model", MODEL);
        requestBody.set("stream", true);
        requestBody.set("enable_thinking", true);

        JSONArray messages = new JSONArray();
        JSONObject message = new JSONObject();
        message.set("role", "user");
        message.set("content", userMessage);
        messages.add(message);

        requestBody.set("messages", messages);

        try {
            URL url = new URL(API_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + API_KEY);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);

            conn.getOutputStream().write(requestBody.toString().getBytes(StandardCharsets.UTF_8));

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)
            );

            String line;
            boolean isThinking = true;

            System.out.println("==================== 思考过程 ====================");

            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data: ")) {
                    String data = line.substring(6).trim();

                    if ("[DONE]".equals(data)) {
                        break;
                    }

                    try {
                        JSONObject chunk = new JSONObject(data);
                        JSONArray choices = chunk.getJSONArray("choices");

                        if (choices != null && !choices.isEmpty()) {
                            JSONObject choice = choices.getJSONObject(0);
                            JSONObject delta = choice.getJSONObject("delta");

                            if (delta != null) {
                                String reasoningContent = delta.getStr("reasoning_content");
                                String content = delta.getStr("content");

                                if (reasoningContent != null && !reasoningContent.isEmpty()) {
                                    System.out.print(reasoningContent);
                                }

                                if (content != null && !content.isEmpty()) {
                                    if (isThinking) {
                                        System.out.println("\n\n==================== 完整回复 ====================");
                                        isThinking = false;
                                    }
                                    System.out.print(content);
                                }
                            }
                        }
                    } catch (Exception e) {
                        // 忽略解析错误的行
                    }
                }
            }

            System.out.println();
            reader.close();
            conn.disconnect();

        } catch (Exception e) {
            System.err.println("发生错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        System.out.println("==================== Hutool AI 流式对话测试 ====================");
        chatStreamWithAi("你是谁？请简单介绍一下自己");
    }
}
