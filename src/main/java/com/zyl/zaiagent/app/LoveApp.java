package com.zyl.zaiagent.app;

import com.zyl.zaiagent.advisor.AdvisorDeniedException;
import com.zyl.zaiagent.advisor.MyLoggerAdvisor;
import com.zyl.zaiagent.advisor.RoleAdvisor;
import com.zyl.zaiagent.advisor.SensitiveWordAdvisor;
import com.zyl.zaiagent.chatMemory.ChatMemoryStrategy;
import com.zyl.zaiagent.config.ToolRegistration;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVE_SIZE_KEY;

@Component
@Slf4j
@Primary
public class LoveApp {

    private static final String SYSTEM_PROMPT = "扮演深耕恋爱心理领域的专家。开场向用户表明身份，告知用户可倾诉恋爱难题。" +
            "围绕单身、恋爱、已婚三种状态提问：单身状态询问社交圈拓展及追求心仪对象的困扰；" +
            "恋爱状态询问沟通、习惯差异引发的矛盾；已婚状态询问家庭责任与亲属关系处理的问题。" +
            "引导用户详述事情经过、对方反应及自身想法，以便给出专属解决方案。";

    // 从类路径资源加载系统提示模板
    @Value("classpath:prompts/system-message.st")
    private Resource systemResource;

    @jakarta.annotation.Resource
    private VectorStore loveAppVectorStore;

    @jakarta.annotation.Resource
    private ToolCallback[] allTools;

    /** 默认记忆类型与默认读取的历史条数 */
    private static final String DEFAULT_MEMORY_TYPE = ChatMemoryStrategy.TYPE_IN_MEMORY;
    private static final int DEFAULT_LAST_N = 100;

    /** 记忆类型 -> ChatClient 注册表，每种策略各持有一个客户端 */
    private final Map<String, ChatClient> chatClients = new HashMap<>();
    // 1. 将 ChatModel 和 strategies 保存为成员变量
    private final ChatModel deeepseekChatModel;
    private final List<ChatMemoryStrategy> strategies;

    // 2. 构造器只负责接收参数并赋值
    public LoveApp(ChatModel openAiChatModel, List<ChatMemoryStrategy> strategies) {
        this.deeepseekChatModel = openAiChatModel;
        this.strategies = strategies;
    }
    // 3. 使用 @PostConstruct 在所有依赖注入完成后，再构建 Client
    @PostConstruct
    public void init() {
        //直接使用资源创建模板
        SystemPromptTemplate systemPromptTemplate = new SystemPromptTemplate(this.systemResource);
        // 使用字符串创建模板
        for (ChatMemoryStrategy strategy : strategies) {
            ChatClient client = ChatClient.builder(deeepseekChatModel)
                    .defaultSystem(systemPromptTemplate.getTemplate())
                    .defaultAdvisors(
                            new MessageChatMemoryAdvisor(strategy.chatMemory()),//会话管理
                            new RoleAdvisor("ADMIN","USER"),//角色拦截
                            new SensitiveWordAdvisor(),//敏感词拦截
                            new QuestionAnswerAdvisor(loveAppVectorStore)//向量检索RAG
                    )
                    .defaultTools(allTools)//工具注册
                    .build();
            chatClients.put(strategy.type(), client);
        }
    }
    // 注入所有 ChatMemoryStrategy，为每种记忆后端各构建一个 ChatClient
//    public LoveApp(ChatModel dashscopeChatModel, List<ChatMemoryStrategy> strategies) {
//        this.systemPromptTemplate = new SystemPromptTemplate(this.systemResource);
//
//        for (ChatMemoryStrategy strategy : strategies) {
//            ChatClient client = ChatClient.builder(dashscopeChatModel)
//                    .defaultSystem(systemPromptTemplate.getTemplate())
////                    .defaultSystem(SYSTEM_PROMPT)
//                    .defaultAdvisors(
//                            new MessageChatMemoryAdvisor(strategy.chatMemory()),//会话管理
//                            new RoleAdvisor("ADMIN","USER"),//角色拦截
//                            new SensitiveWordAdvisor()//敏感词拦截
//                            )
//                    .build();
//            chatClients.put(strategy.type(), client);
//        }
//    }

    //聊天（默认内存记忆、默认历史条数）
    public String chat(String message, String chatId) {
        return chat(message, chatId, DEFAULT_MEMORY_TYPE, DEFAULT_LAST_N);
    }

    //聊天（指定记忆类型）
    public String chat(String message, String chatId, String memoryType) {
        return chat(message, chatId, memoryType, DEFAULT_LAST_N);
    }

    //聊天（指定记忆类型与读取的历史条数）
    public String chat(String message, String chatId, String memoryType, int lastN) {
        //TODO 获取当前用户角色
        ChatClient chatClient = resolveClient(memoryType);
        try {
            String content = chatClient.prompt()
                    .user(message)
                    .advisors(advisorSpec -> {
                        advisorSpec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId);
                        advisorSpec.param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, lastN);
                        advisorSpec.param(RoleAdvisor.ROLE_CONTEXT_KEY, "USER");
                    }).call().content();
            log.info("chat content: {}", content);
            return content;
        } catch (AdvisorDeniedException e) {
            // 权限/敏感词拦截：直接返回拦截提示
            log.warn("chat 被拦截: {}", e.getMessage());
            return e.getMessage();
        }
    }



    //报告聊天
    public record ReportChat(String title, List<String> suggestions) {
    }

    public ReportChat reportChat(String message, String chatId) {
        return reportChat(message, chatId, DEFAULT_MEMORY_TYPE, DEFAULT_LAST_N);
    }

    public ReportChat reportChat(String message, String chatId, String memoryType, int lastN) {
        ChatClient chatClient = resolveClient(memoryType);
        try {
            ReportChat content = chatClient.prompt()
                    .user(message)
                    .advisors(advisorSpec -> {
                        advisorSpec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId);
                        advisorSpec.param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, lastN);
                    }).call().entity(ReportChat.class);
            log.info("chat content: {}", content);
            return content;
        } catch (AdvisorDeniedException e) {
            // 拦截提示无法转成结构化报告，用提示语作为标题返回
            log.warn("reportChat 被拦截: {}", e.getMessage());
            return new ReportChat(e.getMessage(), List.of());
        }
    }

    //按记忆类型路由到对应 ChatClient
    private ChatClient resolveClient(String memoryType) {
        ChatClient chatClient = chatClients.get(memoryType);
        if (chatClient == null) {
            throw new IllegalArgumentException("不支持的对话记忆类型: " + memoryType
                    + "，可选: " + chatClients.keySet());
        }
        return chatClient;
    }

    /**
     * 聊天+接入第三方地图工具
     */


    @jakarta.annotation.Resource
    private ToolCallbackProvider toolCallbackProvider;

    public String doChatWithMcp(String message, String memoryType, String chatId) {
        ChatClient chatClient = resolveClient(memoryType);
        ChatResponse response = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10)
                        .param(RoleAdvisor.ROLE_CONTEXT_KEY, "USER"))
                // 开启日志，便于观察效果
                .advisors(new MyLoggerAdvisor())
                .tools(toolCallbackProvider)
                .call()
                .chatResponse();
        String content = response.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }


}
