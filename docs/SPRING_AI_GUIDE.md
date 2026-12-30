# Spring AI 功能与代码对照文档（云栖酒店）

本项目以「云栖酒店」为业务场景，系统演示 Spring AI 2.1.1 的核心能力。前端为 `src/main/resources/static/` 下的原生静态页面（零构建依赖），启动后访问 `http://localhost:8080` 即可逐项联动测试。

## 一、运行与模式切换

```bash
# CMD 下运行
set JAVA_HOME=D:\java\jdk-17.0.3.1
set PATH=%JAVA_HOME%\bin;%PATH%
mvn spring-boot:run
```

| 模式 | 配置 | 说明 |
| --- | --- | --- |
| 千问真实模型（默认） | `aiim.demo-mode=false` + `QWEN_API_KEY` | 经 `spring-ai-starter-model-openai` 的 OpenAI 兼容模式调用千问：默认 `qwen-plus` + `text-embedding-v3`，端点 `https://cn-beijing.maas.qianwenaiapi.com/compatible-mode/v1`（密钥放 `application-local.yml` 或环境变量，不入库） |
| 演示模式 | `set AIIM_DEMO_MODE=true` | 使用 `LocalDemoChatModel` + `LocalDemoEmbeddingModel`，无需有效 API Key 即可跑通全部 Spring AI 链路（含真实向量检索与 SSE 流式） |

可选环境变量：`QWEN_BASE_URL`、`QWEN_MODEL`（如 `qwen-max`、`qwen4-max`）、`QWEN_EMBEDDING_MODEL`（如 `text-embedding-v4`）。

查看当前模式：`GET /api/ai/status`。

## 二、功能总表

| # | Spring AI 能力 | 酒店业务场景 | 关键 API | 主要代码 | 接口 |
| --- | --- | --- | --- | --- | --- |
| 1 | ChatClient 基础对话 | 前台问答 | `ChatClient.prompt().user().call().content()` | `config/ChatClientConfig.java`、`service/HotelAiService.java#chat` | `POST /api/ai/chat` |
| 2 | 流式输出 | 打字机式酒店介绍 | `.stream().content()` → `Flux<String>` | `HotelAiService#stream`、`AiController#stream` | `POST /api/ai/stream` |
| 3 | PromptTemplate | 个性化入住欢迎词 | `PromptTemplate.builder().template().render(Map)` | `HotelAiService#renderWelcome` | `POST /api/ai/prompt-template` |
| 4 | 结构化输出 | 房型推荐自动转 Java 对象 | `.call().entity(HotelRecommendation.class)` | `dto/HotelRecommendation.java`、`HotelAiService#recommend` | `POST /api/ai/recommend` |
| 5 | 对话记忆 | 多轮酒店咨询 | `MessageWindowChatMemory` + `MessageChatMemoryAdvisor` + `MemoryAdvisor.CONVERSATION_ID` | `ChatClientConfig#chatMemory`、`HotelAiService#chatWithMemory` | `POST /api/ai/memory` |
| 6 | 工具调用 | AI 查房态/查价/下单/查单 | `@Tool(description=...)` + `ToolCallbacks.from()` | `tool/HotelTools.java`、`HotelAiService#agent` | `POST /api/ai/agent` |
| 7 | RAG 检索增强 | 酒店政策知识库问答 | `Document` → `EmbeddingModel` → `SimpleVectorStore` → `QuestionAnswerAdvisor` | `service/HotelKnowledgeBase.java`、`ChatClientConfig#questionAnswerAdvisor`、`HotelAiService#answerWithRag` | `POST /api/ai/rag`、`POST /api/ai/rag/search` |
| 8 | 业务数据与联动 | 房态/订单 REST，供前端与工具共享 | `HotelService` | `service/HotelService.java`、`controller/HotelController.java` | `GET /api/hotel/rooms`、`GET/POST /api/hotel/bookings` |

## 三、逐功能详解

### 1. 基础对话（ChatClient + System Prompt）

**原理**：Spring Boot 自动配置 `ChatClient.Builder`（底层绑定 `ChatModel`）。在 `ChatClientConfig` 中通过 `builder.defaultSystem(...)` 设定统一人设，之后每次 `chatClient.prompt()` 都会继承该 System Prompt。

**关键代码**（`config/ChatClientConfig.java`）：

```java
@Bean
public ChatClient chatClient(ChatClient.Builder builder) {
    return builder
            .defaultSystem("你是云栖酒店的 AI 顾问，回答简洁、准确、礼貌，优先使用中文。")
            .build();
}
```

**调用**（`HotelAiService#chat`）：

```java
public String chat(String message) {
    return chatClient.prompt().user(message).call().content();
}
```

**请求示例**：

```json
POST /api/ai/chat
{"message": "酒店有哪些房型？"}
```

**学习要点**：`ChatClient` 是线程安全的流式门面，`prompt()` 每次创建新的请求规格；`defaultSystem` 是全局默认，`system(...)` 可在单次请求覆盖。

---

### 2. 流式输出（Streaming / SSE）

**原理**：`.stream().content()` 返回 `Flux<String>`；Controller 声明 `produces = MediaType.TEXT_EVENT_STREAM_VALUE`，Spring MVC 将每个元素包装为 SSE `data:` 事件，前端用 `fetch` + `ReadableStream` 逐块追加。

**关键代码**（`AiController#stream`）：

```java
@PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<String> stream(@Valid @RequestBody ChatRequest request) {
    return aiService.stream(request.message());
}
```

**演示模型实现**（`LocalDemoChatModel#stream`）：把完整回复按 3 个字符切分为多个 `ChatResponse`，因此演示模式下也能看到真实逐字效果；真实模式下由模型直接产生 token 流。

**前端解析**（`static/app.js#sendStream`）：读取 `res.body.getReader()`，按 `\n` 切行，提取 `data:` 前缀内容追加到页面。

---

### 3. Prompt 模板（PromptTemplate）

**原理**：把固定话术与动态变量分离，使用 `{变量名}` 占位符，调用 `render(Map)` 生成最终文本，避免字符串拼接和注入风险。

**关键代码**（`HotelAiService#renderWelcome`）：

```java
String template = """
        你是云栖酒店礼宾部。请为客人 {guestName} 生成一段入住欢迎词，
        房型为 {roomType}，入住 {nights} 晚，入住事由：{occasion}。
        语气温暖专业，控制在 80 字以内。
        """;
String rendered = PromptTemplate.builder().template(template).build().render(Map);
return new PromptTemplateResponse(rendered, chatClient.prompt().user(rendered).call().content());
```

**返回**包含 `renderedPrompt` 与 `answer`，前端同时展示模板渲染结果和模型输出，便于对照学习。

---

### 4. 结构化输出（Structured Output）

**原理**：`.entity(Class<T>)` 在底层向模型追加 JSON Schema 约束提示，并把模型返回的 JSON 自动反序列化为 Java 对象。

**目标类型**（`dto/HotelRecommendation.java`）：

```java
public record HotelRecommendation(
        String roomType, double budget, int guests, String reason, int score) {}
```

**调用**（`HotelAiService#recommend`）：

```java
return chatClient.prompt().user(prompt).call().entity(HotelRecommendation.class);
```

**请求 / 响应**：

```json
POST /api/ai/recommend
{"query": "想要安静、能看江景、含早餐", "guests": 2, "budget": 1000}

{"roomType":"豪华江景大床房","budget":880,"guests":2,
 "reason":"安静高楼层、含双早、步行 5 分钟到江边，适合休闲入住","score":95}
```

**学习要点**：record / POJO 均可作为目标类型；复杂集合可用 `ParameterizedTypeReference` 重载。

---

### 5. 对话记忆（ChatMemory + Advisor）

**原理**：`MessageWindowChatMemory` 维护固定窗口的消息列表，`MessageChatMemoryAdvisor` 在模型调用前把历史消息注入 Prompt、调用后把本轮问答写回记忆；`conversationId` 用于隔离不同用户的会话。

**配置**（`ChatClientConfig#chatMemory`）：

```java
@Bean
public ChatMemory chatMemory(@Value("${aiim.memory.window-size:20}") int windowSize) {
    return MessageWindowChatMemory.builder()
            .chatMemoryRepository(new InMemoryChatMemoryRepository())
            .maxMessages(windowSize)
            .build();
}
```

**调用**（`HotelAiService#chatWithMemory`）：

```java
MessageChatMemoryAdvisor advisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
return chatClient.prompt()
        .advisors(spec -> spec.param(MemoryAdvisor.CONVERSATION_ID, sessionId).advisors(advisor))
        .user(message).call().content();
```

**测试方式**：前端「5 对话记忆」中保持同一个 `sessionId`，先发「我打算住 2 晚」，再发「帮我推荐房型」，观察模型是否记住前文。

> 版本提示：Spring AI 2.1.1 中 `ChatMemory` / `MessageChatMemoryAdvisor` 已标记 deprecated（后续由 `spring-ai-session` 取代），当前版本仍可正常使用。

---

### 6. 工具调用（Function Calling / @Tool）

**原理**：在方法上标注 `@Tool(description = ...)`，Spring AI 将方法签名与描述转换为工具 Schema 传给模型；真实模型根据用户输入自主决定是否调用工具，框架负责执行并把结果回传模型继续生成。

**工具定义**（`tool/HotelTools.java`）：

```java
@Component
public class HotelTools {
    @Tool(description = "查询云栖酒店当前可预订的房型，可按入住人数和每晚最高预算筛选")
    public List<Room> listAvailableRooms(int guests, double maxPrice) { ... }

    @Tool(description = "根据房间编号查询房型名称与每晚价格")
    public String getRoomPrice(String roomId) { ... }

    @Tool(description = "为客人创建酒店预订，返回预订号和总金额；需提供房间编号、客人姓名、入住晚数")
    public Booking bookRoom(String roomId, String guestName, int nights) { ... }

    @Tool(description = "根据预订号查询订单详情")
    public String getBooking(String bookingId) { ... }
}
```

**真实模型调用**（`HotelAiService#agent`）：

```java
String answer = chatClient.prompt()
        .user(message)
        .toolCallbacks(ToolCallbacks.from(hotelTools))
        .call().content();
```

**演示模式**：没有真实模型时，服务层按关键词调用同一批 `@Tool` 方法，并返回 `AgentResponse(answer, toolCalls)` 展示工具调用轨迹，方便先理解「工具 Schema → 业务方法 → 结果回填」的数据流。

**推荐试句**：「查询可订房型」「R201 多少钱」「预订 R201 2 晚」「查订单」。

---

### 7. RAG 检索增强（Embedding + VectorStore + Advisor）

**完整链路**：

```
酒店政策文档(Document) → EmbeddingModel 向量化 → SimpleVectorStore 存储
用户问题 → QuestionAnswerAdvisor 执行 similaritySearch(Top-K)
        → 命中文档注入 Prompt 上下文({context}) → ChatModel 生成有据回答
```

**① 知识库初始化**（`service/HotelKnowledgeBase.java`）：启动时将 7 篇酒店政策文档（入住/早餐/设施/交通/取消/房型/宠物）写入向量库。

```java
vectorStore.add(documents());   // Document(id, text, Map.of("title", title, ...))
```

**② 向量库与 Advisor 配置**（`config/ChatClientConfig.java`）：

```java
@Bean public VectorStore vectorStore(EmbeddingModel embeddingModel) {
    return SimpleVectorStore.builder(embeddingModel).build();
}

@Bean public QuestionAnswerAdvisor questionAnswerAdvisor(VectorStore vectorStore, ...) {
    return QuestionAnswerAdvisor.builder(vectorStore)
            .searchRequest(SearchRequest.builder().topK(topK).similarityThreshold(threshold).build())
            .promptTemplate(PromptTemplate.builder()
                    .template("请仅依据以下酒店知识库资料回答问题...\n知识库资料：\n{context}")
                    .build())
            .build();
}
```

**③ 问答与检索可视化的区别**：

- `POST /api/ai/rag` → `.advisors(questionAnswerAdvisor).user(question).call().content()`，由 Advisor 自动完成检索 + 注入 + 回答。
- `POST /api/ai/rag/search` → 直接调用 `vectorStore.similaritySearch(...)`，返回命中文档与相似度分数，便于理解 RAG 的检索阶段。

**④ 演示模式嵌入模型**（`demo/LocalDemoEmbeddingModel.java`）：用字符 bigram 哈希生成 64 维归一化向量，使相似文本的余弦相似度更高，因此无 API Key 时 RAG 仍能真实检索出「早餐」「宠物」等对应文档。

---

### 8. 酒店业务数据与前后端联动

- `HotelService` 用内存集合管理 6 个房型和订单，是 AI 工具与 REST API 的**唯一数据源**，保证「AI 预订」与「手动预订」状态一致。
- `HotelController` 暴露 `GET /api/hotel/rooms`、`GET /api/hotel/bookings`、`POST /api/hotel/bookings`。
- `static/index.html` + `app.js` 将 8 个模块集成在一个页面，每个模块标注对应 Spring AI 知识点与接口路径，可直接点按钮对照服务端代码观察效果。

## 四、代码目录速查

```
src/main/java/com/example/aiim/
├── AiimApplication.java                 # 启动类
├── config/ChatClientConfig.java         # ChatClient / ChatMemory / VectorStore / QuestionAnswerAdvisor
├── demo/                                # 无密钥演示模型（ChatModel + EmbeddingModel）
│   ├── DemoAiConfiguration.java
│   ├── LocalDemoChatModel.java
│   └── LocalDemoEmbeddingModel.java
├── controller/
│   ├── AiController.java                # 7 个 Spring AI 功能接口
│   ├── HotelController.java             # 酒店业务 REST
│   └── ChatController.java              # 初始脚手架兼容接口 /api/chat
├── dto/                                 # 请求/响应与结构化输出 record
├── model/                               # Room / Booking
├── service/
│   ├── HotelAiService.java              # 各 AI 功能统一封装
│   ├── HotelKnowledgeBase.java          # RAG 文档初始化与检索
│   ├── HotelService.java                # 酒店业务数据层
│   └── ChatService.java                 # 初始脚手架服务
└── tool/HotelTools.java                 # @Tool 工具集
src/main/resources/
├── application.yml                      # 模型与演示模式配置
└── static/                              # 前端页面（index.html / style.css / app.js）
docs/SPRING_AI_GUIDE.md                  # 本文档
```

## 五、测试

```bash
mvn test
```

新增测试覆盖：酒店业务服务、@Tool 工具、全部 AI 功能端点（通过 MockMvc）、向量检索、演示模型，以及 `AGENTS.md` 约定校验。全部通过后方可视为完成。
