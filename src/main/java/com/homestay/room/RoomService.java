package com.homestay.room;

import com.homestay.shared.BusinessException;
import com.homestay.shared.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final HomestayService homestayService;

    public RoomService(RoomRepository roomRepository, HomestayService homestayService) {
        this.roomRepository = roomRepository;
        this.homestayService = homestayService;
    }

    /** Gồm cả phòng đang ẩn, dành cho trang quản trị. */
    public List<Room> getAllRooms() {
        return roomRepository.findAllByOrderByHomestay_IdAscIdAsc();
    }

    /** Lấy cả phòng đang ẩn, dành cho trang quản trị. */
    public Room getRoom(Long id) {
        return roomRepository.findWithHomestayById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy phòng."));
    }

    public Room getActiveRoom(Long id) {
        return roomRepository.findByIdAndActiveTrue(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy phòng."));
    }

    /** Khóa phòng đến hết transaction của nơi gọi, để các lượt đặt cùng phòng chạy lần lượt. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Room lockActiveRoom(Long id) {
        return roomRepository.findByIdForUpdate(id).filter(Room::isActive)
            .orElseThrow(() -> new BusinessException("Phòng hiện không khả dụng."));
    }

    @Transactional
    public Room create(RoomRequest request) {
        return roomRepository.save(Room.builder()
            .homestay(homestayService.getHomestay(request.getHomestayId()))
            .title(request.getTitle())
            .pricePerNight(request.getPricePerNight())
            .maxGuests(request.getMaxGuests())
            .bedrooms(request.getBedrooms())
            .bathrooms(request.getBathrooms())
            .description(request.getDescription())
            .imageUrl(request.getImageUrl())
            .build());
    }

    /**
     * Không đổi homestay của phòng, vì các đơn đã đặt sẽ hiện sai nơi ở.
     * Giá mới chỉ áp dụng cho đơn mới: mỗi booking đã lưu tổng tiền riêng.
     */
    @Transactional
    public void update(Long id, RoomRequest request) {
        Room room = getRoom(id);
        room.setTitle(request.getTitle());
        room.setPricePerNight(request.getPricePerNight());
        room.setMaxGuests(request.getMaxGuests());
        room.setBedrooms(request.getBedrooms());
        room.setBathrooms(request.getBathrooms());
        room.setDescription(request.getDescription());
        room.setImageUrl(request.getImageUrl());
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        roomRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy phòng."))
            .setActive(active);
    }
}
