# aiim · 云栖酒店 Spring AI 学习项目

Spring Boot 4.2.1 + Spring AI 2.1.1（Java 17 / Maven），以「云栖酒店」业务场景系统演示 Spring AI 核心能力，并提供前后端联动的网页实验室。

## 环境要求

- JDK 17+（本机需显式设置 `JAVA_HOME=D:\java\jdk-17.0.3.1`）
- Maven 3.9+（或 IDE 内置 Maven）

## 快速启动

```cmd
set JAVA_HOME=D:\java\jdk-17.0.3.1
set PATH=%JAVA_HOME%\bin;%PATH%
mvn spring-boot:run
```

打开浏览器访问 **http://localhost:8080**，即可在页面中逐项测试 8 个功能模块。

默认开启 **演示模式**（`aiim.demo-mode=true`），无需 API Key 即可跑通全部 Spring AI 链路（ChatClient、SSE 流式、PromptTemplate、结构化输出、对话记忆、@Tool 工具调用、RAG 向量检索）。

切换到真实模型：

```cmd
set OPENAI_API_KEY=你的真实密钥
set AIIM_DEMO_MODE=false
mvn spring-boot:run
```

可选环境变量：`OPENAI_BASE_URL`（兼容 OpenAI 协议的端点，如阿里云百炼）、`OPENAI_MODEL`、`OPENAI_EMBEDDING_MODEL`。

## 功能一览

| # | Spring AI 能力 | 酒店业务 | 接口 |
| --- | --- | --- | --- |
| 1 | ChatClient 基础对话 | 前台问答 | `POST /api/ai/chat` |
| 2 | 流式输出 SSE | 打字机式酒店介绍 | `POST /api/ai/stream` |
| 3 | PromptTemplate | 个性化入住欢迎词 | `POST /api/ai/prompt-template` |
| 4 | 结构化输出 `.entity()` | 房型推荐 → Java record | `POST /api/ai/recommend` |
| 5 | ChatMemory + Advisor | 多轮咨询记忆 | `POST /api/ai/memory` |
| 6 | `@Tool` Function Calling | 查房态/查价/下单/查单 | `POST /api/ai/agent` |
| 7 | RAG：Embedding + VectorStore + QuestionAnswerAdvisor | 酒店政策知识库问答 | `POST /api/ai/rag`、`POST /api/ai/rag/search` |
| 8 | 酒店业务 REST | 房态与订单 | `GET /api/hotel/rooms`、`GET/POST /api/hotel/bookings` |

**详细功能说明、调用链路、关键代码与示例见 [docs/SPRING_AI_GUIDE.md](docs/SPRING_AI_GUIDE.md)**。

## 构建与测试

```cmd
mvn test
mvn clean package
```

## 协作约定

本项目遵循 [AGENTS.md](AGENTS.md)：每次改动后编写/更新测试并全量通过，追加记录到 [commit.md](commit.md)，再执行一次 git commit。
