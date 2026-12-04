package com.homestay.repository;

import com.homestay.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUser_UsernameOrderByCheckInDateDesc(String username);
    boolean existsByRoom_IdAndStatusNotAndCheckInDateLessThanAndCheckOutDateGreaterThan(
        Long roomId, String excludedStatus, java.time.LocalDate checkOutDate, java.time.LocalDate checkInDate);
}
