package com.homestay.web;

import com.homestay.room.HomestayService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final HomestayService homestayService;

    public HomeController(HomestayService homestayService) {
        this.homestayService = homestayService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("results", homestayService.getFeatured());
        return "index";
    }
}
