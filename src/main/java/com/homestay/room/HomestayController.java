package com.homestay.room;

import com.homestay.shared.BusinessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.function.Supplier;

@Controller
class HomestayController {

    private final HomestayService homestayService;

    HomestayController(HomestayService homestayService) {
        this.homestayService = homestayService;
    }

    @GetMapping("/homestays")
    String list(@ModelAttribute("search") RoomSearchRequest search, BindingResult bindingResult, Model model) {
        model.addAttribute("results", searchOrShowError(() -> homestayService.search(search), bindingResult, model));
        return "homestays";
    }

    @GetMapping("/homestays/{homestayId}")
    String detail(@PathVariable Long homestayId, @ModelAttribute("search") RoomSearchRequest search,
                  BindingResult bindingResult, Model model) {
        model.addAttribute("homestay", homestayService.getHomestay(homestayId));
        model.addAttribute("rooms",
            searchOrShowError(() -> homestayService.findRooms(homestayId, search), bindingResult, model));
        return "homestay-detail";
    }

    private <T> List<T> searchOrShowError(Supplier<List<T>> query, BindingResult bindingResult, Model model) {
        try {
            if (bindingResult.hasErrors()) {
                throw new BusinessException("Thông tin tìm kiếm không hợp lệ.");
            }
            return query.get();
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return List.of();
        }
    }
}
