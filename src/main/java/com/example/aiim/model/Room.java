package com.example.aiim.model;

import java.util.List;

public record Room(
        String id,
        String name,
        String roomType,
        double pricePerNight,
        int capacity,
        boolean available,
        String view,
        List<String> amenities
) {
}
