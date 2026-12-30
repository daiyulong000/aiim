package com.example.aiim.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("你是云栖酒店的 AI 顾问，回答简洁、准确、礼貌，优先使用中文。")
                .build();
    }

    /** 对话记忆：滑动窗口 + 内存仓库，按 conversationId 隔离多轮会话 */
    @Bean
    public ChatMemory chatMemory(@Value("${aiim.memory.window-size:20}") int windowSize) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(windowSize)
                .build();
    }

    /** RAG 向量库：本地 SimpleVectorStore，EmbeddingModel 由千问 text-embedding-v3 或演示模型提供 */
    @Bean
    public VectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }

    /** RAG Advisor：自动检索相似文档并注入 Prompt 上下文 */
    @Bean
    public QuestionAnswerAdvisor questionAnswerAdvisor(
            VectorStore vectorStore,
            @Value("${aiim.rag.top-k:3}") int topK,
            @Value("${aiim.rag.similarity-threshold:0.0}") double threshold) {
        return QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder()
                        .topK(topK)
                        .similarityThreshold(threshold)
                        .build())
                .promptTemplate(PromptTemplate.builder()
                        .template("""
                                请仅依据以下酒店知识库资料回答用户问题，资料未提及的内容请如实说明。
                                用户问题：{query}
                                知识库资料：
                                {question_answer_context}
                                """)
                        .build())
                .build();
    }
}
