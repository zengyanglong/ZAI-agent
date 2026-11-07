package com.zyl.zaiagent.chatMemory;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 对话记忆的存储载体（Kryo 序列化对象）
 * 只保留可稳定还原的角色与内容，避免直接序列化 Spring AI 的 Message 内部结构
 */
public class ChatSession implements Serializable {

    private List<StoredMessage> messages = new ArrayList<>();

    // Kryo 反序列化需要无参构造
    public ChatSession() {
    }

    public ChatSession(List<StoredMessage> messages) {
        this.messages = messages != null ? messages : new ArrayList<>();
    }

    public static ChatSession empty() {
        return new ChatSession(new ArrayList<>());
    }

    public List<StoredMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<StoredMessage> messages) {
        this.messages = messages != null ? messages : new ArrayList<>();
    }

    /**
     * 单条消息：role 取值 user / assistant / system，content 为消息文本
     */
    public static class StoredMessage implements Serializable {

        private String role;

        private String content;

        // Kryo 反序列化需要无参构造
        public StoredMessage() {
        }

        public StoredMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }

}
