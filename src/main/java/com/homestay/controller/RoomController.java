package com.homestay.controller;

import com.homestay.dto.RoomSearchRequest;
import com.homestay.exception.BusinessException;
import com.homestay.service.RoomService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Controller
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping("/rooms")
    public String listRooms(@ModelAttribute("search") RoomSearchRequest search, BindingResult bindingResult, Model model) {
        try {
            if (bindingResult.hasErrors()) {
                throw new BusinessException("Thông tin tìm kiếm không hợp lệ.");
            }
            model.addAttribute("rooms", roomService.search(search));
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("rooms", List.of());
        }
        return "rooms";
    }

    @GetMapping("/rooms/{id}")
    public String roomDetail(@PathVariable Long id, Model model) {
        model.addAttribute("room", roomService.getActiveRoom(id));
        return "room-detail";
    }
}
