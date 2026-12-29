package com.example.aiim.controller;

import com.example.aiim.dto.ChatResponse;
import com.example.aiim.model.Booking;
import com.example.aiim.model.Room;
import com.example.aiim.service.HotelService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/hotel")
public class HotelController {

    private final HotelService hotelService;

    public HotelController(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    @GetMapping("/rooms")
    public List<Room> rooms() {
        return hotelService.listRooms();
    }

    @GetMapping("/bookings")
    public List<Booking> bookings() {
        return hotelService.listBookings();
    }

    @PostMapping("/bookings")
    public Booking book(@RequestBody BookingRequest request) {
        return hotelService.createBooking(request.roomId(), request.guestName(), request.nights());
    }

    public record BookingRequest(
            @NotBlank String roomId,
            @NotBlank String guestName,
            @Positive int nights
    ) {
    }
}
