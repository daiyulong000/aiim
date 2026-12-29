package com.example.aiim.service;

import com.example.aiim.model.Booking;
import com.example.aiim.model.Room;
import com.example.aiim.tool.HotelTools;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HotelServiceTest {

    private final HotelService hotelService = new HotelService();
    private final HotelTools hotelTools = new HotelTools(hotelService);

    @Test
    void listsRoomsAndFiltersByGuestsAndBudget() {
        assertEquals(6, hotelService.listRooms().size());
        List<Room> matches = hotelService.findAvailableRooms(3, 1300);
        assertFalse(matches.isEmpty());
        assertTrue(matches.stream().allMatch(r -> r.available() && r.capacity() >= 3 && r.pricePerNight() <= 1300));
    }

    @Test
    void bookingCalculatesTotalAndMarksRoomUnavailable() {
        Booking booking = hotelService.createBooking("R101", "张三", 3);
        assertEquals(480.0 * 3, booking.totalPrice());
        assertEquals("CONFIRMED", booking.status());
        assertTrue(booking.id().startsWith("BK-"));
        assertTrue(hotelService.findRoomById("R101").orElseThrow().available() == false);
        assertTrue(hotelTools.getBooking(booking.id()).contains("张三"));
    }

    @Test
    void bookingRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> hotelService.createBooking("R101", " ", 1));
        assertThrows(IllegalArgumentException.class, () -> hotelService.createBooking("R101", "张三", 0));
        assertThrows(IllegalArgumentException.class, () -> hotelService.createBooking("NOT_EXIST", "张三", 1));
        assertThrows(IllegalStateException.class, () -> hotelService.createBooking("R302", "张三", 1));
    }

    @Test
    void toolMethodsReturnBusinessData() {
        List<Room> rooms = hotelTools.listAvailableRooms(2, 1000);
        assertFalse(rooms.isEmpty());
        assertTrue(hotelTools.getRoomPrice("R201").contains("880"));
        assertTrue(hotelTools.getRoomPrice("UNKNOWN").contains("未找到"));
    }
}
