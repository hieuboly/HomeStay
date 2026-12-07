package com.homestay.booking;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

interface BookingRepository extends JpaRepository<Booking, Long> {
    @EntityGraph(attributePaths = "room.homestay")
    List<Booking> findByUser_UsernameOrderByCheckInDateDesc(String username);

    @EntityGraph(attributePaths = "room.homestay")
    Page<Booking> findAllByOrderByIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"room.homestay", "user"})
    Optional<Booking> findWithDetailsById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select booking from Booking booking where booking.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        select count(booking) > 0 from Booking booking
        where booking.room.id = :roomId
          and booking.status in :occupying
          and booking.checkInDate < :checkOut
          and booking.checkOutDate > :checkIn
        """)
    boolean existsOverlapping(@Param("roomId") Long roomId,
                              @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut,
                              @Param("occupying") Collection<BookingStatus> occupying);

    @Query("""
        select distinct booking.room.id from Booking booking
        where booking.status in :occupying
          and booking.checkInDate < :checkOut
          and booking.checkOutDate > :checkIn
        """)
    Set<Long> findOccupiedRoomIds(@Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut,
                                  @Param("occupying") Collection<BookingStatus> occupying);

    @Modifying
    @Query("""
        update Booking booking set booking.status = com.homestay.booking.BookingStatus.EXPIRED
        where booking.status = com.homestay.booking.BookingStatus.PENDING and booking.createdAt < :cutoff
        """)
    int expirePendingCreatedBefore(@Param("cutoff") LocalDateTime cutoff);
}
