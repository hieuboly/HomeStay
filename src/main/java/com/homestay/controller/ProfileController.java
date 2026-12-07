package com.homestay.controller;

import com.homestay.service.AccountService;
import com.homestay.service.BookingService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Clock;
import java.time.LocalDate;

@Controller
public class ProfileController {

    private final AccountService accountService;
    private final BookingService bookingService;
    private final Clock clock;

    public ProfileController(AccountService accountService, BookingService bookingService, Clock clock) {
        this.accountService = accountService;
        this.bookingService = bookingService;
        this.clock = clock;
    }

    @GetMapping("/profile")
    public String profile(Authentication authentication, Model model) {
        var user = accountService.getUser(authentication.getName());

        model.addAttribute("user", user);
        model.addAttribute("today", LocalDate.now(clock));
        model.addAttribute("bookings", bookingService.getBookingHistory(user.getUsername()));
        return "profile";
    }
}
