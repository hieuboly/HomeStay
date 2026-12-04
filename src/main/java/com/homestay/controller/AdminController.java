package com.homestay.controller;

import com.homestay.entity.Room;
import com.homestay.dto.RoomRequest;
import com.homestay.service.BookingService;
import com.homestay.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final RoomService roomService;
    private final BookingService bookingService;

    public AdminController(RoomService roomService, BookingService bookingService) {
        this.roomService = roomService;
        this.bookingService = bookingService;
    }

    @GetMapping
    public String adminDashboard(Model model) {
        model.addAttribute("roomRequest", new RoomRequest());
        model.addAttribute("rooms", roomService.getAllRooms());
        model.addAttribute("bookings", bookingService.getAllBookings());
        return "admin";
    }

    @PostMapping("/rooms")
    public String createRoom(@Valid @ModelAttribute("roomRequest") RoomRequest request,
                             BindingResult bindingResult,
                             Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            model.addAttribute("rooms", roomService.getAllRooms());
            model.addAttribute("bookings", bookingService.getAllBookings());
            return "admin";
        }
        Room room = Room.builder()
            .title(request.getTitle())
            .city(request.getCity())
            .pricePerNight(request.getPricePerNight())
            .maxGuests(request.getMaxGuests())
            .bedrooms(request.getBedrooms())
            .bathrooms(request.getBathrooms())
            .rating(request.getRating())
            .description(request.getDescription())
            .imageUrl(request.getImageUrl())
            .active(true)
            .build();

        roomService.save(room);
        return "redirect:/admin";
    }
}
