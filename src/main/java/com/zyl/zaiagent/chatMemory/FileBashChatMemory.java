package com.zyl.zaiagent.chatMemory;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.zyl.zaiagent.chatMemory.ChatSession.StoredMessage;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 文件存储的聊天记忆（Kryo 二进制序列化）
 * 每个对话(conversationId)对应存储目录下的一个 .bin 文件，
 * 文件内容为 {@link ChatSession} 对象经 Kryo 序列化后的字节流
 * 始终作为 Bean 存在，由 FileChatMemoryStrategy 在文件模式下引用（便于其他代码直接注入）
 * 配置为相对路径时，以项目根目录为基准解析，不会落到 target 等构建输出目录下
 */

@Slf4j
@Component
public class FileBashChatMemory implements ChatMemory {

    /**
     * 构建输出目录名，向上查找项目根目录时需要跳过
     */
    private static final Set<String> BUILD_OUTPUT_DIRS = Set.of("target", "build", "out", "classes", "test-classes", "generated-sources", "generated-test-sources");

    /**
     * 项目根目录标志文件
     */
    private static final String[] ROOT_MARKERS = {"pom.xml", "build.gradle", "build.gradle.kts", ".git"};

    private final File memoryDir;

    /**
     * 每个对话文件一把锁，避免并发读写互相覆盖
     */
    private final Map<String, Object> fileLocks = new ConcurrentHashMap<>();

    public FileBashChatMemory(
            @Value("${custom.chat-memory.file.directory:./data/chat-memory}") String directory) {
        this.memoryDir = resolveDirectory(directory);
        FileUtil.mkdir(this.memoryDir);
        log.info("对话记忆文件存储目录: {}", this.memoryDir.getAbsolutePath());
    }

    /**
     * 绝对路径直接使用，相对路径以项目根目录为基准解析
     */
    private static File resolveDirectory(String directory) {
        String path = StrUtil.blankToDefault(directory, "./data/chat-memory");
        File dir = new File(path);
        if (dir.isAbsolute()) {
            return dir;
        }
        // 去掉 "./" 前缀，避免拼出带冗余分隔符的路径
        String relative = path.replaceFirst("^\\.[/\\\\]+", "");
        return new File(findProjectRoot(), relative);
    }

    /**
     * 从工作目录逐级向上定位项目根目录（含 pom.xml / build.gradle / .git 的目录），
     * 途中跳过 target、classes 等构建输出目录，避免 IDE 或构建工具把工作目录设在输出目录时
     * 把记忆文件写进构建产物里；找不到则退回工作目录
     */
    private static File findProjectRoot() {
        File userDir = new File(System.getProperty("user.dir")).getAbsoluteFile();
        File current = userDir;
        while (current != null) {
            if (isProjectRoot(current)) {
                return current;
            }
            if (!BUILD_OUTPUT_DIRS.contains(current.getName().toLowerCase())) {
                return userDir;
            }
            current = current.getParentFile();
        }
        return userDir;
    }

    private static boolean isProjectRoot(File dir) {
        for (String marker : ROOT_MARKERS) {
            if (new File(dir, marker).exists()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        if (messages == null || messages.isEmpty()) {
            return;
        }
        File file = memoryFile(conversationId);
        synchronized (lockFor(conversationId)) {
            ChatSession session = readSession(file);
            for (Message message : messages) {
                MessageType type = message.getMessageType();
                // 仅持久化可稳定还原的 USER/ASSISTANT 消息
                if (type != MessageType.USER && type != MessageType.ASSISTANT) {
                    continue;
                }
                session.getMessages().add(new StoredMessage(type.getValue(),
                        StrUtil.nullToEmpty(message.getText())));
            }
            writeFile(file, KryoUtil.serialize(session));
        }
    }

    /**
     * 写文件前确保存储目录存在（目录可能在运行期间被清理），并保证异常日志带上目标文件路径
     */
    private void writeFile(File file, byte[] bytes) {
        try {
            FileUtil.mkdir(file.getParentFile());
            FileUtil.writeBytes(bytes, file);
        }
        catch (Exception e) {
            log.error("写入对话记忆文件失败: {}", file.getAbsolutePath(), e);
            throw e;
        }
    }

    @Override
    public List<Message> get(String conversationId, int lastN) {
        List<Message> messages = new ArrayList<>();
        for (StoredMessage stored : readSession(memoryFile(conversationId)).getMessages()) {
            String role = StrUtil.nullToEmpty(stored.getRole());
            String content = StrUtil.nullToEmpty(stored.getContent());
            if (MessageType.USER.getValue().equals(role)) {
                messages.add(new UserMessage(content));
            }
            else if (MessageType.ASSISTANT.getValue().equals(role)) {
                messages.add(new AssistantMessage(content));
            }
            else if (MessageType.SYSTEM.getValue().equals(role)) {
                messages.add(new SystemMessage(content));
            }
        }
        if (lastN > 0 && messages.size() > lastN) {
            messages = messages.subList(messages.size() - lastN, messages.size());
        }
        return messages;
    }

    @Override
    public void clear(String conversationId) {
        FileUtil.del(memoryFile(conversationId));
        fileLocks.remove(conversationId);
    }

    private Object lockFor(String conversationId) {
        return fileLocks.computeIfAbsent(conversationId, k -> new Object());
    }

    /**
     * 对话ID对应的存储文件，对文件名做安全字符过滤
     */
    private File memoryFile(String conversationId) {
        String safeId = StrUtil.blankToDefault(conversationId, "default").replaceAll("[^\\w\\-.]", "_");
        return new File(memoryDir, safeId + ".bin");
    }

    private ChatSession readSession(File file) {
        if (!file.exists()) {
            return ChatSession.empty();
        }
        try {
            byte[] bytes = FileUtil.readBytes(file);
            ChatSession session = KryoUtil.deserialize(bytes, ChatSession.class);
            return session != null ? session : ChatSession.empty();
        }
        catch (Exception e) {
            log.warn("读取对话记忆文件失败，将按空记忆处理: {}", file, e);
            return ChatSession.empty();
        }
    }

}
