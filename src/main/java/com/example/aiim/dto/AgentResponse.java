package com.example.aiim.dto;

import java.util.List;

public record AgentResponse(String answer, List<String> toolCalls) {
}
