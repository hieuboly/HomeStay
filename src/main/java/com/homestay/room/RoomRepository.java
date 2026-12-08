package com.homestay.room;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

interface RoomRepository extends JpaRepository<Room, Long> {
    @EntityGraph(attributePaths = "homestay")
    List<Room> findAllByOrderByHomestay_IdAscIdAsc();

    @EntityGraph(attributePaths = "homestay")
    Optional<Room> findWithHomestayById(Long id);

    @EntityGraph(attributePaths = "homestay")
    Optional<Room> findByIdAndActiveTrue(Long id);

    List<Room> findByHomestay_IdAndActiveTrueOrderByPricePerNightAsc(Long homestayId);

    @Query("""
        select room from Room room join fetch room.homestay homestay
        where room.active = true
          and lower(homestay.city) like lower(concat('%', :city, '%'))
        order by homestay.rating desc, homestay.id, room.pricePerNight
        """)
    List<Room> findActiveByCity(@Param("city") String city);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select room from Room room where room.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);
}
