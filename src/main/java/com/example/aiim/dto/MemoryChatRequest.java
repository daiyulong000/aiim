package com.example.aiim.dto;

import jakarta.validation.constraints.NotBlank;

public record MemoryChatRequest(
        @NotBlank(message = "sessionId must not be blank") String sessionId,
        @NotBlank(message = "message must not be blank") String message
) {
}
