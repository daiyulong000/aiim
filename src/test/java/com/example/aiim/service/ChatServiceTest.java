package com.example.aiim.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatServiceTest {

    @Test
    void chatReturnsModelAnswer() {
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(chatClient.prompt().user("hello").call().content()).thenReturn("hi there");
        ChatService service = new ChatService(chatClient);

        assertEquals("hi there", service.chat("hello"));
    }

    @Test
    void chatRejectsBlankMessage() {
        ChatService service = new ChatService(mock(ChatClient.class));
        assertThrows(IllegalArgumentException.class, () -> service.chat("  "));
    }
}
