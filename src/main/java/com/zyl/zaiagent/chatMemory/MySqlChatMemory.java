package com.zyl.zaiagent.chatMemory;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.zyl.zaiagent.entity.ChatMessageEntity;
import com.zyl.zaiagent.mapper.ChatMessageMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @Author: zhaoyl
 * @Date: 2023/2/7 14:34
 * @Description: 基于MySql的聊天记忆实现
 *
 */


@Slf4j
@Component
public class MySqlChatMemory implements ChatMemory {

    private final ChatMessageMapper chatMessageMapper;

    public MySqlChatMemory(ChatMessageMapper chatMessageMapper) {
        this.chatMessageMapper = chatMessageMapper;
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        if (messages == null || messages.isEmpty()) {
            return;
        }
        for (Message message : messages) {
            MessageType type = message.getMessageType();
            // 仅持久化可稳定还原的 USER/ASSISTANT 消息，与 FileBashChatMemory 保持一致
            if (type != MessageType.USER && type != MessageType.ASSISTANT) {
                continue;
            }
            ChatMessageEntity entity = new ChatMessageEntity();
            entity.setConversationId(StrUtil.blankToDefault(conversationId, "default"));
            entity.setRole(type.getValue());
            entity.setContent(StrUtil.nullToEmpty(message.getText()));
            chatMessageMapper.insert(entity);
        }
    }

    @Override
    public List<Message> get(String conversationId, int lastN) {
        String safeId = StrUtil.blankToDefault(conversationId, "default");
        LambdaQueryWrapper<ChatMessageEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ChatMessageEntity::getConversationId, safeId)
                    .orderByAsc(ChatMessageEntity::getId);
        
        List<ChatMessageEntity> entities = chatMessageMapper.selectList(queryWrapper);
        
        if (lastN > 0 && entities.size() > lastN) {
            entities = entities.subList(entities.size() - lastN, entities.size());
        }

        List<Message> messages = new ArrayList<>();
        for (ChatMessageEntity entity : entities) {
            String role = StrUtil.nullToEmpty(entity.getRole());
            String content = StrUtil.nullToEmpty(entity.getContent());
            if (MessageType.USER.getValue().equals(role)) {
                messages.add(new UserMessage(content));
            } else if (MessageType.ASSISTANT.getValue().equals(role)) {
                messages.add(new AssistantMessage(content));
            } else if (MessageType.SYSTEM.getValue().equals(role)) {
                messages.add(new SystemMessage(content));
            }
        }
        return messages;
    }

    @Override
    public void clear(String conversationId) {
        String safeId = StrUtil.blankToDefault(conversationId, "default");
        LambdaUpdateWrapper<ChatMessageEntity> deleteWrapper = new LambdaUpdateWrapper<>();
        deleteWrapper.eq(ChatMessageEntity::getConversationId, safeId);
        chatMessageMapper.delete(deleteWrapper);
    }
}
