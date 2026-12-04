package com.homestay.controller;

import com.homestay.entity.Room;
import com.homestay.dto.BookingRequest;
import com.homestay.service.BookingService;
import com.homestay.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class BookingController {

    private final RoomService roomService;
    private final BookingService bookingService;

    public BookingController(RoomService roomService, BookingService bookingService) {
        this.roomService = roomService;
        this.bookingService = bookingService;
    }

    @GetMapping("/booking/{roomId}")
    public String bookingForm(@PathVariable Long roomId, Model model) {
        model.addAttribute("room", roomService.getRoomById(roomId));
        model.addAttribute("bookingRequest", new BookingRequest());
        return "booking-form";
    }

    @PostMapping("/booking/{roomId}")
    public String submitBooking(@PathVariable Long roomId,
                                @Valid @ModelAttribute("bookingRequest") BookingRequest bookingRequest,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model) {
        Room room = roomService.getRoomById(roomId);
        if (bindingResult.hasErrors()) {
            model.addAttribute("room", room);
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            return "booking-form";
        }

        try {
            String username = authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal()) ? authentication.getName() : null;
            var booking = bookingService.createBooking(roomId, username, bookingRequest);
            return "redirect:/booking/success/" + booking.getId();
        } catch (IllegalArgumentException ex) {
            model.addAttribute("room", room);
            model.addAttribute("errorMessage", ex.getMessage());
            return "booking-form";
        }
    }

    @GetMapping("/booking/success/{bookingId}")
    public String bookingSuccess(@PathVariable Long bookingId, Authentication authentication, Model model) {
        boolean administrator = authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        model.addAttribute("booking", bookingService.getBookingById(bookingId, authentication.getName(), administrator));
        return "booking-success";
    }
}
