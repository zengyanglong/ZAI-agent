# Z-AI-Agent

> 一个用于 **AI Agent 学习** 的 Spring Boot 实战项目：从零体验大模型调用的多种姿势，逐步构建包含对话记忆、Advisor 拦截链、权限与内容安全的企业级 AI 应用雏形。

## ✨ 项目定位

本项目不追求"大而全"，而是以**学习路径**为主线，每个模块对应 AI Agent 开发的一个核心知识点：

- 多种调用大模型的方式（原生 HTTP / SDK / LangChain4j / Spring AI / 本地 Ollama）
- 自定义 `ChatModel` 实现（对接 OpenAI 兼容协议）
- 对话记忆（内存 / 文件持久化，策略模式可插拔）
- Spring AI Advisor 拦截链（日志、重读提示、角色权限、敏感词风控）

## 🛠 技术栈

| 技术 | 版本 | 用途 |
|---|---|---|
| Java | 21 | 语言运行时 |
| Spring Boot | 3.4.4 | 应用框架 |
| Spring AI | 1.0.0-M6 | AI 应用抽象层（ChatClient / ChatModel / Advisor） |
| spring-ai-alibaba | 1.0.0-M6.1 | 阿里云百炼（DashScope）模型接入 |
| dashscope-sdk-java | 2.21.1 | 百炼官方 SDK 直调 |
| LangChain4j (dashscope) | 1.0.0-beta2 | LangChain 风格调用对比 |
| Hutool | 5.8.37 | HTTP 原生调用 / 文件读写 |
| Kryo | 5.6.2 | 对话记忆二进制序列化 |
| sensitive-word | 0.29.5 | 敏感词校验（内置大规模违禁词词典） |
| Knife4j / springdoc | 4.4.0 | 在线 API 文档 |
| Lombok | - | 样板代码简化 |

## 📁 项目结构

```
src/main/java/com/zyl/zaiagent
├── ZAiAgentApplication.java        # 启动类
├── advisor/                        # ★ Spring AI Advisor 拦截链
│   ├── MyLoggerAdvisor.java        #   请求/响应日志（CallAround + StreamAround）
│   ├── ReReadingAdvisor.java       #   Re2 重读提示，增强模型推理
│   ├── RoleAdvisor.java            #   RBAC 角色权限拦截（上下文角色 + 白名单）
│   ├── SensitiveWordAdvisor.java   #   敏感词拦截（BLOCK 拦截 / MASK 脱敏，词典+词表+正则）
│   └── AdvisorDeniedException.java #   拦截统一异常（兼容 entity 结构化输出）
├── app/
│   └── LoveApp.java                # ★ 业务示例：恋爱心理助手（多记忆后端注册表）
├── chatMemory/                     # ★ 对话记忆体系（策略模式）
│   ├── ChatMemoryStrategy.java     #   记忆策略接口
│   ├── InMemoryChatMemoryStrategy.java  # 内存策略
│   ├── FileChatMemoryStrategy.java      # 文件策略
│   ├── FileBashChatMemory.java     #   文件存储实现（每会话一个 .bin）
│   ├── ChatSession.java            #   Kryo 序列化载体
│   └── KryoUtil.java               #   Kryo 工具（ThreadLocal 线程安全）
├── config/
│   └── ChatModelConfig.java        # ChatModel Bean 装配
├── controller/
│   └── HealthController.java       # 健康检查 + ChatClient 基础用法演示
├── demo/invoke/                    # ★ 学习区：同一问题的 6 种大模型调用方式
│   ├── HutoolAiInvoke.java         #   HTTP 直调（非流式）
│   ├── HutoolAiStreamInvoke.java   #   HTTP 直调（SSE 流式）
│   ├── SdkAiInvoke.java            #   DashScope 官方 SDK
│   ├── LangChainAiInvoke.java      #   LangChain4j
│   ├── SpringAIAiInvoke.java       #   Spring AI ChatClient
│   └── OllamaAiInvoke.java         #   本地 Ollama 模型
└── service/
    ├── CustomQwenChatModel.java    # ★ 手写 ChatModel：对接 OpenAI 兼容协议
    └── ChatModelService.java
```

## 🚀 快速开始

### 环境要求

- JDK 21+
- Maven 3.8+（或使用自带 `mvnw`）
- 通义千问 API Key（[阿里云百炼控制台](https://bailian.console.aliyun.com/) 申请）

### 配置

编辑 `src/main/resources/application.yaml`，替换为自己的密钥（切勿提交真实 Key）：

```yaml
spring:
  ai:
    dashscope:
      api-key: sk-your-dashscope-key        # 百炼 API Key
custom:
  qwen:
    base-url: https://<your-endpoint>/v1/chat/completions   # OpenAI 兼容地址
    api-key: sk-your-key
    model: qwen-max
  chat-memory:
    file:
      directory: ./data/chat-memory         # 对话记忆文件存储目录
```

### 运行

```bash
# 启动应用（端口 8123，上下文路径 /api）
mvnw spring-boot:run

# 健康检查
curl http://localhost:8123/api/health

# 在线接口文档
# http://localhost:8123/api/doc.html
```

### 运行测试

```bash
mvnw test                                # 全部测试
mvnw test -Dtest=LoveAppTest#chat        # 单个测试方法
```

> 说明：`LoveAppTest`、`CustomQwenChatModelIntegrationTest` 为**集成测试**，需要真实 API Key 与外网连通。

## 📚 核心功能详解

### 1. 对话记忆：策略模式 + 注册表

`LoveApp` 注入全部 `ChatMemoryStrategy` 实现，按类型构建 `Map<String, ChatClient>`，调用时传参选择后端：

```java
loveApp.chat("你好", chatId);                                   // 内存记忆（默认）
loveApp.chat("你好", chatId, ChatMemoryStrategy.TYPE_FILE);      // 文件记忆
loveApp.chat("你好", chatId, ChatMemoryStrategy.TYPE_FILE, 10);  // 文件记忆 + 最近10条
```

文件记忆基于 **Kryo 二进制序列化**：每个会话对应 `data/chat-memory/{conversationId}.bin`，内容为 `ChatSession`（role + content 列表）。

新增存储后端只需实现 `ChatMemoryStrategy` 并注册为 Bean（提供唯一 `type()`），零侵入接入。

### 2. Advisor 拦截链

按 `order` 组成环绕链，在模型调用前后插入横切能力：

```java
ChatClient.builder(chatModel)
        .defaultAdvisors(
                new MessageChatMemoryAdvisor(chatMemory),  // 对话记忆
                new RoleAdvisor("ADMIN"),                  // 角色权限
                new SensitiveWordAdvisor())                // 敏感词（内置词典）
        .build();
```

| Advisor | 作用 | 拦截行为 |
|---|---|---|
| `MyLoggerAdvisor` | 记录请求/响应日志 | 放行 |
| `ReReadingAdvisor` | 引导模型重读问题（Re2） | 改写输入后放行 |
| `RoleAdvisor` | 校验上下文角色是否在白名单 | 未命中抛 `AdvisorDeniedException` |
| `SensitiveWordAdvisor` | 词典/词表/正则三重检查 | BLOCK 抛异常；MASK 脱敏后继续 |

> 设计要点：BLOCK 拦截**抛类型化异常**而非返回伪造文本响应——后者在 `.entity()` 结构化输出路径下会导致 JSON 解析失败，由应用层统一捕获并决定返回形态。

### 3. 敏感词校验

```java
new SensitiveWordAdvisor()                                        // 内置词典，BLOCK 模式
SensitiveWordAdvisor.withBuiltInDictionary(Mode.MASK, 0)          // 脱敏模式
new SensitiveWordAdvisor("自定义词A", "自定义词B")                  // 仅手动词表
```

### 4. 多种模型调用方式对比（`demo/invoke`）

学习区并列实现了同一对话请求的 6 种写法，便于对比各方案的抽象层级与适用场景：原生 HTTP（含 SSE 流式）→ 官方 SDK → LangChain4j → Spring AI → 本地 Ollama。

## 🧪 学习路线建议

1. **初识**：跑通 `demo/invoke` 六种调用，理解大模型 API 的请求/响应/流式协议
2. **抽象**：阅读 `CustomQwenChatModel`，理解 Spring AI `ChatModel` 接口如何屏蔽厂商差异
3. **记忆**：从 `InMemoryChatMemory` 到 `FileBashChatMemory`，理解会话上下文的持久化设计
4. **拦截**：研究 `advisor` 包四个 Advisor，掌握 Spring AI 的责任链扩展机制
5. **进阶方向**：RAG（`QuestionAnswerAdvisor` + VectorStore）、Function Calling、多 Agent 编排

## ⚠️ 注意事项

- `application.yaml` 中的 API Key 请替换为个人密钥；真实密钥不应提交到远程仓库，建议用环境变量注入
- Spring AI `1.0.0-M6` 为里程碑版本，`1.0.0 GA` 后 Advisor API（`AdvisedRequest` → `ChatClientRequest`）与记忆接口有破坏性变更，升级时需适配
- Windows 下相对路径基准为进程工作目录（Maven 测试时通常为项目根目录）

## 📄 License

学习用途，WTFPL / 随意使用。
