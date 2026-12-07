package com.homestay.room;

import java.math.BigDecimal;
import java.util.List;

/** Một homestay cùng các phòng phù hợp điều kiện tìm kiếm, phòng rẻ nhất đứng đầu. */
public record HomestayResult(Homestay homestay, List<Room> rooms) {
    public BigDecimal lowestPrice() {
        return rooms.getFirst().getPricePerNight();
    }
}
