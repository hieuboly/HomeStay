package com.homestay.room;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
class RoomController {

    private final RoomService roomService;

    RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping("/rooms/{id}")
    String roomDetail(@PathVariable Long id, Model model) {
        model.addAttribute("room", roomService.getActiveRoom(id));
        return "room-detail";
    }
}
