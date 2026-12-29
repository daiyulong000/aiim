package com.example.aiim.controller;

import com.example.aiim.dto.ChatRequest;
import com.example.aiim.dto.ChatResponse;
import com.example.aiim.service.ChatService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatControllerTest {

    @Test
    void chatReturnsAnswer() {
        ChatService chatService = mock(ChatService.class);
        when(chatService.chat("hello")).thenReturn("hi");
        ChatController controller = new ChatController(chatService);

        ChatResponse response = controller.chat(new ChatRequest("hello"));
        assertEquals("hi", response.answer());
    }
}
