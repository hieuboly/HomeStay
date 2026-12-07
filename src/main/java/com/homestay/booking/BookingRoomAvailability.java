package com.homestay.booking;

import com.homestay.room.RoomAvailability;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Set;

@Component
class BookingRoomAvailability implements RoomAvailability {

    private final BookingRepository bookingRepository;

    BookingRoomAvailability(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @Override
    public Set<Long> findOccupiedRoomIds(LocalDate checkIn, LocalDate checkOut) {
        return bookingRepository.findOccupiedRoomIds(checkIn, checkOut, BookingStatus.OCCUPYING);
    }
}
