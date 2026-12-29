package com.example.aiim.dto;

/** Spring AI 结构化输出目标类型：LLM 输出自动绑定为该 record */
public record HotelRecommendation(
        String roomType,
        double budget,
        int guests,
        String reason,
        int score
) {
}
