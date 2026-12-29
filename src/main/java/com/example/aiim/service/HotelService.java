package com.example.aiim.service;

import com.example.aiim.model.Booking;
import com.example.aiim.model.Room;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class HotelService {

    private final List<Room> rooms = new CopyOnWriteArrayList<>(List.of(
            new Room("R101", "标准大床房", "STANDARD", 480.0, 2, true, "城景",
                    List.of("免费WiFi", "免费停车", "24小时热水")),
            new Room("R102", "舒适双床房", "STANDARD", 520.0, 2, true, "城景",
                    List.of("免费WiFi", "免费停车", "双早")),
            new Room("R201", "豪华江景大床房", "DELUXE", 880.0, 2, true, "江景",
                    List.of("免费WiFi", "双早", "高楼层", "浴缸")),
            new Room("R202", "行政江景套房", "SUITE", 1280.0, 3, true, "江景",
                    List.of("免费WiFi", "双早", "行政酒廊", "独立客厅")),
            new Room("R301", "亲子主题套房", "FAMILY", 1180.0, 4, true, "园景",
                    List.of("免费WiFi", "儿童乐园", "双早", "加床")),
            new Room("R302", "特价无窗房", "ECONOMY", 360.0, 1, false, "无窗",
                    List.of("免费WiFi"))
    ));

    private final Map<String, Booking> bookings = new ConcurrentHashMap<>();

    public List<Room> listRooms() {
        return List.copyOf(rooms);
    }

    public List<Room> findAvailableRooms(int guests, double maxPrice) {
        return rooms.stream()
                .filter(Room::available)
                .filter(r -> r.capacity() >= guests)
                .filter(r -> r.pricePerNight() <= maxPrice)
                .toList();
    }

    public Optional<Room> findRoomById(String roomId) {
        return rooms.stream().filter(r -> r.id().equalsIgnoreCase(roomId)).findFirst();
    }

    public synchronized Booking createBooking(String roomId, String guestName, int nights) {
        if (guestName == null || guestName.isBlank()) {
            throw new IllegalArgumentException("guestName must not be blank");
        }
        if (nights <= 0) {
            throw new IllegalArgumentException("nights must be positive");
        }
        Room room = findRoomById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + roomId));
        if (!room.available()) {
            throw new IllegalStateException("room is not available: " + roomId);
        }
        int idx = rooms.indexOf(room);
        rooms.set(idx, new Room(room.id(), room.name(), room.roomType(), room.pricePerNight(),
                room.capacity(), false, room.view(), room.amenities()));
        Booking booking = new Booking(
                "BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                room.id(), room.name(), guestName.trim(), nights,
                room.pricePerNight() * nights, "CONFIRMED", LocalDateTime.now());
        bookings.put(booking.id(), booking);
        return booking;
    }

    public List<Booking> listBookings() {
        return List.copyOf(bookings.values());
    }

    public Optional<Booking> findBookingById(String bookingId) {
        return Optional.ofNullable(bookings.get(bookingId));
    }
}
