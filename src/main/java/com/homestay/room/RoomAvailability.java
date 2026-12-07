package com.homestay.room;

import java.time.LocalDate;
import java.util.Set;

/** Module booking cài đặt interface này, nhờ vậy module room không phụ thuộc ngược vào booking. */
public interface RoomAvailability {
    Set<Long> findOccupiedRoomIds(LocalDate checkIn, LocalDate checkOut);
}
