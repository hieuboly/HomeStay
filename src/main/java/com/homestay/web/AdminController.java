package com.homestay.web;

import com.homestay.payment.PaymentService;
import com.homestay.room.HomestayRequest;
import com.homestay.room.HomestayService;
import com.homestay.room.RoomRequest;
import com.homestay.shared.BusinessException;
import com.homestay.booking.BookingService;
import com.homestay.room.RoomService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final HomestayService homestayService;
    private final RoomService roomService;
    private final BookingService bookingService;
    private final PaymentService paymentService;

    public AdminController(HomestayService homestayService, RoomService roomService,
                           BookingService bookingService, PaymentService paymentService) {
        this.homestayService = homestayService;
        this.roomService = roomService;
        this.bookingService = bookingService;
        this.paymentService = paymentService;
    }

    @GetMapping
    public String adminDashboard(@RequestParam(defaultValue = "0") int page, Model model) {
        return dashboard(page, model);
    }

    @PostMapping("/homestays")
    public String createHomestay(@Valid @ModelAttribute("homestayRequest") HomestayRequest request,
                                 BindingResult bindingResult,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            return dashboard(0, model);
        }
        homestayService.create(request);
        return "redirect:/admin";
    }

    @PostMapping("/rooms")
    public String createRoom(@Valid @ModelAttribute("roomRequest") RoomRequest request,
                             BindingResult bindingResult,
                             Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            return dashboard(0, model);
        }
        roomService.create(request);
        return "redirect:/admin";
    }

    @PostMapping("/rooms/{id}/active")
    public String setRoomActive(@PathVariable Long id, @RequestParam boolean active) {
        roomService.setActive(id, active);
        return "redirect:/admin";
    }

    @PostMapping("/bookings/{id}/confirm")
    public String confirmBooking(@PathVariable Long id, RedirectAttributes redirect) {
        return runOrShowError(() -> bookingService.confirm(id), redirect);
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancelBooking(@PathVariable Long id, RedirectAttributes redirect) {
        return runOrShowError(() -> bookingService.cancelByAdmin(id), redirect);
    }

    @PostMapping("/payments/{id}/refunded")
    public String markRefunded(@PathVariable Long id, RedirectAttributes redirect) {
        return runOrShowError(() -> paymentService.markRefunded(id), redirect);
    }

    private String runOrShowError(Runnable action, RedirectAttributes redirect) {
        try {
            action.run();
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }

    private String dashboard(int page, Model model) {
        if (!model.containsAttribute("homestayRequest")) {
            model.addAttribute("homestayRequest", new HomestayRequest());
        }
        if (!model.containsAttribute("roomRequest")) {
            model.addAttribute("roomRequest", new RoomRequest());
        }
        model.addAttribute("homestays", homestayService.getAll());
        model.addAttribute("rooms", roomService.getAllRooms());
        model.addAttribute("refunds", paymentService.getRefundsRequired());
        model.addAttribute("bookings", bookingService.getBookings(page));
        return "admin";
    }
}
