package com.example.aiim.dto;

public record PromptTemplateRequest(
        String guestName,
        String roomType,
        int nights,
        String occasion
) {
}
