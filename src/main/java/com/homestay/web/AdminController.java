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
    public String bookings(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("refunds", paymentService.getRefundsRequired());
        model.addAttribute("bookings", bookingService.getBookings(page));
        return "admin";
    }

    @GetMapping("/homestays")
    public String homestays(Model model) {
        return homestaysPage(null, model);
    }

    @PostMapping("/homestays")
    public String createHomestay(@Valid @ModelAttribute("homestayRequest") HomestayRequest request,
                                 BindingResult bindingResult,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            return homestaysPage("homestay", model);
        }
        homestayService.create(request);
        return "redirect:/admin/homestays";
    }

    @PostMapping("/rooms")
    public String createRoom(@Valid @ModelAttribute("roomRequest") RoomRequest request,
                             BindingResult bindingResult,
                             Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            return homestaysPage("room", model);
        }
        roomService.create(request);
        return "redirect:/admin/homestays";
    }

    @GetMapping("/homestays/{id}/edit")
    public String editHomestay(@PathVariable Long id, Model model) {
        model.addAttribute("homestayRequest", HomestayRequest.from(homestayService.getHomestay(id)));
        return "admin-homestay-edit";
    }

    @PostMapping("/homestays/{id}/edit")
    public String updateHomestay(@PathVariable Long id,
                                 @Valid @ModelAttribute("homestayRequest") HomestayRequest request,
                                 BindingResult bindingResult,
                                 Model model, RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            return "admin-homestay-edit";
        }
        homestayService.update(id, request);
        redirect.addFlashAttribute("successMessage", "Đã lưu homestay.");
        return "redirect:/admin/homestays";
    }

    @GetMapping("/rooms/{id}/edit")
    public String editRoom(@PathVariable Long id, Model model) {
        var room = roomService.getRoom(id);
        model.addAttribute("room", room);
        model.addAttribute("roomRequest", RoomRequest.from(room));
        return "admin-room-edit";
    }

    @PostMapping("/rooms/{id}/edit")
    public String updateRoom(@PathVariable Long id,
                             @Valid @ModelAttribute("roomRequest") RoomRequest request,
                             BindingResult bindingResult,
                             Model model, RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            model.addAttribute("room", roomService.getRoom(id));
            return "admin-room-edit";
        }
        roomService.update(id, request);
        redirect.addFlashAttribute("successMessage", "Đã lưu phòng.");
        return "redirect:/admin/homestays";
    }

    @PostMapping("/rooms/{id}/active")
    public String setRoomActive(@PathVariable Long id, @RequestParam boolean active) {
        roomService.setActive(id, active);
        return "redirect:/admin/homestays";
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

    /** openForm: form đang nhập lỗi cần mở sẵn, hoặc null. */
    private String homestaysPage(String openForm, Model model) {
        model.addAttribute("openForm", openForm);
        if (!model.containsAttribute("homestayRequest")) {
            model.addAttribute("homestayRequest", new HomestayRequest());
        }
        if (!model.containsAttribute("roomRequest")) {
            model.addAttribute("roomRequest", new RoomRequest());
        }
        model.addAttribute("homestays", homestayService.getAll());
        model.addAttribute("rooms", roomService.getAllRooms());
        return "admin-homestays";
    }
}
