package com.homestay.service;

import com.homestay.domain.BookingStatus;
import com.homestay.dto.RoomRequest;
import com.homestay.dto.RoomSearchRequest;
import com.homestay.entity.Room;
import com.homestay.exception.BusinessException;
import com.homestay.exception.NotFoundException;
import com.homestay.repository.RoomRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    public List<Room> getFeaturedRooms() {
        return roomRepository.findTop4ByActiveTrueOrderByRatingDescIdAsc();
    }

    /** Gồm cả phòng đang ẩn, dành cho trang quản trị. */
    public List<Room> getAllRooms() {
        return roomRepository.findAll(Sort.by("id"));
    }

    public List<Room> search(RoomSearchRequest request) {
        String city = request.getCity() == null ? "" : request.getCity().trim();
        int guests = request.getGuestCount() == null ? 1 : request.getGuestCount();
        LocalDate checkIn = request.getCheckInDate();
        LocalDate checkOut = request.getCheckOutDate();
        if (checkIn == null && checkOut == null) {
            return roomRepository.search(city, guests);
        }
        if (checkIn == null || checkOut == null) {
            throw new BusinessException("Vui lòng chọn cả ngày đến và ngày đi.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException("Ngày đi phải sau ngày đến.");
        }
        return roomRepository.searchAvailable(city, guests, checkIn, checkOut, BookingStatus.OCCUPYING);
    }

    public Room getActiveRoom(Long id) {
        return roomRepository.findByIdAndActiveTrue(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy phòng."));
    }

    @Transactional
    public Room create(RoomRequest request) {
        return roomRepository.save(Room.builder()
            .title(request.getTitle())
            .city(request.getCity())
            .pricePerNight(request.getPricePerNight())
            .maxGuests(request.getMaxGuests())
            .bedrooms(request.getBedrooms())
            .bathrooms(request.getBathrooms())
            .rating(request.getRating())
            .description(request.getDescription())
            .imageUrl(request.getImageUrl())
            .build());
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        roomRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy phòng."))
            .setActive(active);
    }
}
