package com.example.aiim.dto;

import java.util.Map;

public record DocumentHit(String id, String content, double score, Map<String, Object> metadata) {
}
