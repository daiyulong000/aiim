package com.example.aiim.model;

import java.time.LocalDateTime;

public record Booking(
        String id,
        String roomId,
        String roomName,
        String guestName,
        int nights,
        double totalPrice,
        String status,
        LocalDateTime createdAt
) {
}
