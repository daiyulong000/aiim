# 改动记录

## 2026-12-29 新增项目协作约定与校验测试
- 改动位置：
  - `AGENTS.md`（新增）：约定每次改动后 commit 并记录到 `commit.md`；每次改动后编写或更新测试，全量通过后才汇报完成。
  - `commit.md`（新增）：用于追加记录每次改动的位置与说明。
  - `src/test/java/com/example/aiim/AgentConventionsTest.java`（新增）：校验 `AGENTS.md` 包含两条规则、`commit.md` 已记录本次改动。
- 改动说明：落实两条 AI 协作流程要求，并以测试固化约定文件，防止后续遗漏。
- 验证结果：`mvn test` 全量通过（6/6）。

## 2026-12-29 实现云栖酒店 Spring AI 全功能学习项目与前后端联动
- 改动位置：
  - `pom.xml`：新增 `spring-ai-vector-store`、`spring-ai-vector-store-advisor`、`spring-ai-rag`、`spring-boot-webmvc-test`。
  - `src/main/resources/application.yml`：新增 `aiim.demo-mode`、`aiim.memory.window-size`、`aiim.rag.*` 与 Embedding 模型配置。
  - `demo/`（新增）：`DemoAiConfiguration`、`LocalDemoChatModel`、`LocalDemoEmbeddingModel`，无有效密钥时驱动全部 Spring AI 链路。
  - `config/ChatClientConfig.java`：扩展 ChatMemory、SimpleVectorStore、QuestionAnswerAdvisor 配置与酒店人设 System Prompt。
  - `model/`（新增）：`Room`、`Booking`；`service/HotelService.java`（新增）：内存房态与订单业务层。
  - `tool/HotelTools.java`（新增）：4 个 `@Tool` 酒店工具（查房态/查价/下单/查单）。
  - `service/HotelKnowledgeBase.java`（新增）：7 篇酒店政策文档向量化写入与相似度检索。
  - `service/HotelAiService.java`（新增）：基础对话、流式、PromptTemplate、结构化输出、对话记忆、工具调用、RAG 问答与检索可视化。
  - `dto/`（新增）：`HotelRecommendation`、`PromptTemplateRequest/Response`、`RecommendationRequest`、`MemoryChatRequest`、`AgentResponse`、`DocumentHit`。
  - `controller/AiController.java`、`controller/HotelController.java`（新增）：8 个功能 REST/SSE 接口与酒店业务接口。
  - `src/main/resources/static/`（新增）：`index.html`、`style.css`、`app.js` 前后端联动网页实验室。
  - `docs/SPRING_AI_GUIDE.md`（新增）、`README.md`（更新）：功能与代码对照文档、运行与模式切换说明。
  - `src/test/java/`（新增）：`HotelServiceTest`、`HotelAiServiceTest`、`SpringAiFeaturesTest`，覆盖业务层、演示模型、向量检索与全端点。
- 改动说明：按酒店业务场景系统实现 Spring AI 2.1.1 核心能力，并提供零构建静态前端与详细功能代码文档；默认演示模式保证无有效密钥亦可学习。
- 验证结果：`mvn test` 全量通过（23/23）。
