package com.example.aiim.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "aiim.demo-mode=true")
@AutoConfigureMockMvc
class SpringAiFeaturesTest {

    @Autowired
    private MockMvc mockMvc;

    @org.springframework.beans.factory.annotation.Value("${spring.ai.openai.chat.options.model}")
    private String chatModel;

    @org.springframework.beans.factory.annotation.Value("${spring.ai.openai.embedding.options.model}")
    private String embeddingModel;

    @Test
    void servesFrontendAndStatus() throws Exception {
        org.junit.jupiter.api.Assertions.assertEquals("qwen-plus", chatModel);
        org.junit.jupiter.api.Assertions.assertEquals("text-embedding-v3", embeddingModel);
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Spring AI")));
        mockMvc.perform(get("/api/ai/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("demo"))
                .andExpect(jsonPath("$.provider").value("qwen"));
    }

    @Test
    void chatAndStreamEndpoints() throws Exception {
        mockMvc.perform(post("/api/ai/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"酒店有哪些房型？\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isNotEmpty());
        mockMvc.perform(post("/api/ai/stream").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"介绍酒店\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void promptTemplateAndStructuredOutputEndpoints() throws Exception {
        mockMvc.perform(post("/api/ai/prompt-template").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guestName\":\"张伟\",\"roomType\":\"豪华江景大床房\",\"nights\":2,\"occasion\":\"出差\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.renderedPrompt").value(org.hamcrest.Matchers.containsString("张伟")))
                .andExpect(jsonPath("$.answer").isNotEmpty());
        mockMvc.perform(post("/api/ai/recommend").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"安静江景\",\"guests\":2,\"budget\":1000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomType").isNotEmpty())
                .andExpect(jsonPath("$.score").isNumber());
    }

    @Test
    void memoryAgentAndRagEndpoints() throws Exception {
        mockMvc.perform(post("/api/ai/memory").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"mvc-session\",\"message\":\"我住 2 晚\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isNotEmpty());
        mockMvc.perform(post("/api/ai/agent").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"查询可订房型\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toolCalls[0]").isNotEmpty());
        mockMvc.perform(post("/api/ai/rag").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"早餐几点？\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isNotEmpty());
        mockMvc.perform(post("/api/ai/rag/search").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"早餐几点？\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").isNotEmpty());
    }

    @Test
    void hotelEndpointsAndValidation() throws Exception {
        mockMvc.perform(get("/api/hotel/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());
        mockMvc.perform(post("/api/hotel/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomId\":\"R102\",\"guestName\":\"王五\",\"nights\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists());
        mockMvc.perform(post("/api/ai/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }
}
