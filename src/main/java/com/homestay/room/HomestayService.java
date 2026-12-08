package com.homestay.room;

import com.homestay.shared.BusinessException;
import com.homestay.shared.NotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class HomestayService {

    private static final int FEATURED_LIMIT = 4;

    private final HomestayRepository homestayRepository;
    private final RoomRepository roomRepository;
    private final RoomAvailability roomAvailability;

    public HomestayService(HomestayRepository homestayRepository, RoomRepository roomRepository,
                           RoomAvailability roomAvailability) {
        this.homestayRepository = homestayRepository;
        this.roomRepository = roomRepository;
        this.roomAvailability = roomAvailability;
    }

    public List<Homestay> getAll() {
        return homestayRepository.findAll(Sort.by("id"));
    }

    public Homestay getHomestay(Long id) {
        return homestayRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy homestay."));
    }

    public List<HomestayResult> getFeatured() {
        return search(new RoomSearchRequest()).stream().limit(FEATURED_LIMIT).toList();
    }

    /** Chỉ trả về homestay còn ít nhất một phòng phù hợp. */
    public List<HomestayResult> search(RoomSearchRequest request) {
        String city = request.getCity() == null ? "" : request.getCity().trim();
        return filter(roomRepository.findActiveByCity(city), request).stream()
            .collect(Collectors.groupingBy(Room::getHomestay, LinkedHashMap::new, Collectors.toList()))
            .entrySet().stream()
            .map(entry -> new HomestayResult(entry.getKey(), entry.getValue()))
            .toList();
    }

    public List<Room> findRooms(Long homestayId, RoomSearchRequest request) {
        return filter(roomRepository.findByHomestay_IdAndActiveTrueOrderByPricePerNightAsc(homestayId), request);
    }

    @Transactional
    public Homestay create(HomestayRequest request) {
        return homestayRepository.save(Homestay.builder()
            .name(request.getName())
            .city(request.getCity())
            .address(request.getAddress())
            .rating(request.getRating())
            .description(request.getDescription())
            .imageUrl(request.getImageUrl())
            .build());
    }

    @Transactional
    public void update(Long id, HomestayRequest request) {
        Homestay homestay = getHomestay(id);
        homestay.setName(request.getName());
        homestay.setCity(request.getCity());
        homestay.setAddress(request.getAddress());
        homestay.setRating(request.getRating());
        homestay.setDescription(request.getDescription());
        homestay.setImageUrl(request.getImageUrl());
    }

    private List<Room> filter(List<Room> rooms, RoomSearchRequest request) {
        int guests = request.getGuestCount() == null ? 1 : request.getGuestCount();
        Set<Long> occupied = findOccupied(request.getCheckInDate(), request.getCheckOutDate());
        return rooms.stream()
            .filter(room -> room.getMaxGuests() >= guests && !occupied.contains(room.getId()))
            .toList();
    }

    private Set<Long> findOccupied(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null && checkOut == null) {
            return Set.of();
        }
        if (checkIn == null || checkOut == null) {
            throw new BusinessException("Vui lòng chọn cả ngày đến và ngày đi.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException("Ngày đi phải sau ngày đến.");
        }
        return roomAvailability.findOccupiedRoomIds(checkIn, checkOut);
    }
}
