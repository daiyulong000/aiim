package com.example.aiim.tool;

import com.example.aiim.model.Booking;
import com.example.aiim.model.Room;
import com.example.aiim.service.HotelService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Spring AI Function Calling 工具集：LLM 通过 @Tool 描述自主选择并调用这些方法。
 */
@Component
public class HotelTools {

    private final HotelService hotelService;

    public HotelTools(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    @Tool(description = "查询云栖酒店当前可预订的房型，可按入住人数和每晚最高预算筛选")
    public List<Room> listAvailableRooms(int guests, double maxPrice) {
        return hotelService.findAvailableRooms(guests, maxPrice);
    }

    @Tool(description = "根据房间编号查询房型名称与每晚价格")
    public String getRoomPrice(String roomId) {
        return hotelService.findRoomById(roomId)
                .map(r -> r.name() + " 每晚 ¥" + r.pricePerNight() + "，最多入住 " + r.capacity() + " 人")
                .orElse("未找到房间：" + roomId);
    }

    @Tool(description = "为客人创建酒店预订，返回预订号和总金额；需提供房间编号、客人姓名、入住晚数")
    public Booking bookRoom(String roomId, String guestName, int nights) {
        return hotelService.createBooking(roomId, guestName, nights);
    }

    @Tool(description = "根据预订号查询订单详情")
    public String getBooking(String bookingId) {
        return hotelService.findBookingById(bookingId)
                .map(b -> b.roomName() + "，" + b.guestName() + "，" + b.nights() + " 晚，总计 ¥" + b.totalPrice())
                .orElse("未找到订单：" + bookingId);
    }
}
