package com.homestay.repository;

import com.homestay.domain.BookingStatus;
import com.homestay.entity.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findTop4ByActiveTrueOrderByRatingDescIdAsc();

    Optional<Room> findByIdAndActiveTrue(Long id);

    @Query("""
        select room from Room room
        where room.active = true
          and lower(room.city) like lower(concat('%', :city, '%'))
          and room.maxGuests >= :guests
        order by room.id
        """)
    List<Room> search(@Param("city") String city, @Param("guests") int guests);

    @Query("""
        select room from Room room
        where room.active = true
          and lower(room.city) like lower(concat('%', :city, '%'))
          and room.maxGuests >= :guests
          and not exists (
              select booking.id from Booking booking
              where booking.room = room
                and booking.status in :occupying
                and booking.checkInDate < :checkOut
                and booking.checkOutDate > :checkIn)
        order by room.id
        """)
    List<Room> searchAvailable(@Param("city") String city, @Param("guests") int guests,
                               @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut,
                               @Param("occupying") Collection<BookingStatus> occupying);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select room from Room room where room.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);
}
