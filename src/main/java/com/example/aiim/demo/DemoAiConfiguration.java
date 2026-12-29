package com.example.aiim.demo;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
@ConditionalOnProperty(name = "aiim.demo-mode", havingValue = "true")
public class DemoAiConfiguration {

    @Bean
    @Primary
    public ChatModel localDemoChatModel() {
        return new LocalDemoChatModel();
    }

    @Bean
    @Primary
    public EmbeddingModel localDemoEmbeddingModel() {
        return new LocalDemoEmbeddingModel();
    }
}
