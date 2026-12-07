package com.homestay.repository;

import com.homestay.domain.BookingStatus;
import com.homestay.entity.Booking;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    @EntityGraph(attributePaths = "room")
    List<Booking> findByUser_UsernameOrderByCheckInDateDesc(String username);

    @EntityGraph(attributePaths = "room")
    Page<Booking> findAllByOrderByIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"room", "user"})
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

    @Modifying
    @Query("""
        update Booking booking set booking.status = com.homestay.domain.BookingStatus.EXPIRED
        where booking.status = com.homestay.domain.BookingStatus.PENDING and booking.createdAt < :cutoff
        """)
    int expirePendingCreatedBefore(@Param("cutoff") LocalDateTime cutoff);
}
