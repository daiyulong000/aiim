# aiim

Spring Boot 4.2.1 + Spring AI 2.1.1 脚手架（Java 17，Maven）。

## 环境要求

- JDK 17+
- Maven 3.9+（或 IDE 内置 Maven）

## 运行

```bash
export OPENAI_API_KEY=your-api-key   # Windows CMD: set OPENAI_API_KEY=your-api-key
mvn spring-boot:run
```

可选环境变量：

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `OPENAI_API_KEY` | 空 | OpenAI API 密钥 |
| `OPENAI_BASE_URL` | `https://api.openai.com` | 兼容 OpenAI 协议的自定义端点 |
| `OPENAI_MODEL` | `gpt-4o-mini` | 模型名称 |

## 接口

`POST http://localhost:8080/api/chat`

```bash
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"message":"Hello, Spring AI!"}'
```

响应：

```json
{"answer":"Hello! How can I help you today?"}
```

## 构建与测试

```bash
mvn test
mvn clean package
```

## 目录结构

```
src/main/java/com/example/aiim/
├── AiimApplication.java          # 启动类
├── config/ChatClientConfig.java  # ChatClient Bean（默认 system prompt）
├── controller/ChatController.java
├── dto/                          # ChatRequest / ChatResponse
└── service/ChatService.java
src/main/resources/application.yml
```
