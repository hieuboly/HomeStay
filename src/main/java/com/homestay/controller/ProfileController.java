package com.homestay.controller;

import com.homestay.service.AccountService;
import com.homestay.service.BookingService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ProfileController {

    private final AccountService accountService;
    private final BookingService bookingService;

    public ProfileController(AccountService accountService, BookingService bookingService) {
        this.accountService = accountService;
        this.bookingService = bookingService;
    }

    @GetMapping("/profile")
    public String profile(Authentication authentication, Model model) {
        var user = accountService.getUser(authentication.getName());

        model.addAttribute("user", user);
        model.addAttribute("bookings", bookingService.getBookingHistory(user.getUsername()));
        return "profile";
    }
}
