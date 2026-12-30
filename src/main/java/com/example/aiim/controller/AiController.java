package com.example.aiim.controller;

import com.example.aiim.dto.AgentResponse;
import com.example.aiim.dto.ChatRequest;
import com.example.aiim.dto.ChatResponse;
import com.example.aiim.dto.DocumentHit;
import com.example.aiim.dto.HotelRecommendation;
import com.example.aiim.dto.MemoryChatRequest;
import com.example.aiim.dto.PromptTemplateRequest;
import com.example.aiim.dto.PromptTemplateResponse;
import com.example.aiim.dto.RecommendationRequest;
import com.example.aiim.service.HotelAiService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final HotelAiService aiService;
    private final boolean demoMode;

    @Value("${spring.ai.openai.chat.options.model:qwen-plus}")
    private String chatModel;

    @Value("${spring.ai.openai.embedding.options.model:text-embedding-v3}")
    private String embeddingModel;

    public AiController(HotelAiService aiService, @Value("${aiim.demo-mode:true}") boolean demoMode) {
        this.aiService = aiService;
        this.demoMode = demoMode;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return new ChatResponse(aiService.chat(request.message()));
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@Valid @RequestBody ChatRequest request) {
        return aiService.stream(request.message());
    }

    @PostMapping("/prompt-template")
    public PromptTemplateResponse promptTemplate(@RequestBody PromptTemplateRequest request) {
        return aiService.renderWelcome(request);
    }

    @PostMapping("/recommend")
    public HotelRecommendation recommend(@Valid @RequestBody RecommendationRequest request) {
        return aiService.recommend(request);
    }

    @PostMapping("/memory")
    public ChatResponse memory(@Valid @RequestBody MemoryChatRequest request) {
        return new ChatResponse(aiService.chatWithMemory(request.sessionId(), request.message()));
    }

    @PostMapping("/agent")
    public AgentResponse agent(@Valid @RequestBody ChatRequest request) {
        return aiService.agent(request.message());
    }

    @PostMapping("/rag")
    public ChatResponse rag(@Valid @RequestBody ChatRequest request) {
        return new ChatResponse(aiService.answerWithRag(request.message()));
    }

    @PostMapping("/rag/search")
    public List<DocumentHit> ragSearch(@Valid @RequestBody ChatRequest request) {
        return aiService.searchKnowledge(request.message());
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of(
                "mode", demoMode ? "demo" : "live",
                "provider", "qwen",
                "chatModel", demoMode ? "local-demo" : chatModel,
                "embeddingModel", demoMode ? "local-demo" : embeddingModel,
                "description", demoMode
                        ? "本地演示模型：无需有效 API Key，可完整体验 ChatClient/流式/结构化输出/记忆/工具/RAG"
                        : "千问真实模型：由 QWEN_API_KEY 驱动（OpenAI 兼容模式）");
    }
}
