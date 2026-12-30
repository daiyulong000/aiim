package com.example.aiim.service;

import com.example.aiim.demo.LocalDemoChatModel;
import com.example.aiim.demo.LocalDemoEmbeddingModel;
import com.example.aiim.dto.AgentResponse;
import com.example.aiim.dto.DocumentHit;
import com.example.aiim.dto.HotelRecommendation;
import com.example.aiim.dto.PromptTemplateResponse;
import com.example.aiim.dto.RecommendationRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "aiim.demo-mode=true")
class HotelAiServiceTest {

    @Autowired
    private HotelAiService aiService;

    @Test
    void chatAndStreamProduceAnswers() {
        assertNotNull(aiService.chat("酒店几点退房？"));
        String streamed = String.join("", aiService.stream("介绍房型").collectList().block());
        assertNotNull(streamed);
        assertFalse(streamed.isEmpty());
    }

    @Test
    void promptTemplateRendersVariablesAndCallsModel() {
        PromptTemplateResponse response = aiService.renderWelcome(
                new com.example.aiim.dto.PromptTemplateRequest("张伟", "豪华江景大床房", 3, "周年纪念"));
        assertTrue(response.renderedPrompt().contains("张伟"));
        assertTrue(response.renderedPrompt().contains("周年纪念"));
        assertNotNull(response.answer());
    }

    @Test
    void structuredOutputBindsToRecord() {
        HotelRecommendation rec = aiService.recommend(new RecommendationRequest("安静江景", 2, 1000));
        assertNotNull(rec.roomType());
        assertTrue(rec.score() > 0);
        assertTrue(rec.budget() > 0);
    }

    @Test
    void memoryAdvisorKeepsConversationContext() {
        String first = aiService.chatWithMemory("test-session", "我打算住 2 晚");
        String second = aiService.chatWithMemory("test-session", "帮我推荐房型");
        assertNotNull(first);
        assertTrue(second.contains("已记住"));
    }

    @Test
    void agentInvokesHotelToolsInDemoMode() {
        AgentResponse rooms = aiService.agent("查询可订房型");
        assertFalse(rooms.toolCalls().isEmpty());
        assertTrue(rooms.answer().contains("房型"));

        AgentResponse booking = aiService.agent("预订 R201 2 晚");
        assertTrue(booking.toolCalls().get(0).startsWith("bookRoom("));
        assertTrue(booking.answer().contains("已通过 @Tool 完成预订"));
    }

    @Test
    void ragRetrievesKnowledgeAndAnswers() {
        List<DocumentHit> hits = aiService.searchKnowledge("早餐几点开始");
        assertFalse(hits.isEmpty());
        String answer = aiService.answerWithRag("早餐几点开始？可以带宠物吗？");
        assertTrue(answer.contains("知识库"));
    }

    @Test
    void demoEmbeddingMakesSimilarTextsCloser() {
        LocalDemoEmbeddingModel embedding = new LocalDemoEmbeddingModel();
        float[] a = embedding.embed("早餐几点开始");
        float[] b = embedding.embed("早餐供应时间");
        float[] c = embedding.embed("宠物政策说明");
        assertTrue(cosine(a, b) > cosine(a, c));
    }

    @Test
    void demoChatModelStreamsMultipleChunks() {
        LocalDemoChatModel model = new LocalDemoChatModel();
        var prompt = new org.springframework.ai.chat.prompt.Prompt("你好");
        assertTrue(model.stream(prompt).collectList().block().size() > 1);
    }

    private double cosine(float[] a, float[] b) {
        double sum = 0;
        for (int i = 0; i < a.length; i++) sum += a[i] * b[i];
        return sum;
    }
}
