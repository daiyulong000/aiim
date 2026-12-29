package com.example.aiim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record RecommendationRequest(
        @NotBlank(message = "query must not be blank") String query,
        @Positive(message = "guests must be positive") int guests,
        @Positive(message = "budget must be positive") double budget
) {
}
