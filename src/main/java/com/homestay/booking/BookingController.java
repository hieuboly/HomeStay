package com.homestay.booking;

import com.homestay.payment.PaymentService;
import com.homestay.room.Room;
import com.homestay.shared.BusinessException;
import com.homestay.room.RoomService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class BookingController {

    private final RoomService roomService;
    private final BookingService bookingService;
    private final PaymentService paymentService;

    public BookingController(RoomService roomService, BookingService bookingService, PaymentService paymentService) {
        this.roomService = roomService;
        this.bookingService = bookingService;
        this.paymentService = paymentService;
    }

    @GetMapping("/booking/{roomId}")
    public String bookingForm(@PathVariable Long roomId,
                              // Nhận sẵn ngày và số khách từ trang tìm kiếm; giá trị sai thì bỏ qua.
                              @ModelAttribute("bookingRequest") BookingRequest bookingRequest,
                              BindingResult bindingResult,
                              Model model) {
        model.addAttribute("room", roomService.getActiveRoom(roomId));
        return "booking-form";
    }

    @PostMapping("/booking/{roomId}")
    public String submitBooking(@PathVariable Long roomId,
                                @Valid @ModelAttribute("bookingRequest") BookingRequest bookingRequest,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model) {
        Room room = roomService.getActiveRoom(roomId);
        if (bindingResult.hasErrors()) {
            model.addAttribute("room", room);
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            return "booking-form";
        }

        try {
            var booking = bookingService.createBooking(roomId, authentication.getName(), bookingRequest);
            return "redirect:/booking/success/" + booking.getId();
        } catch (BusinessException ex) {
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
        model.addAttribute("paymentMethods", paymentService.getMethods());
        return "booking-success";
    }

    @PostMapping("/bookings/{bookingId}/pay")
    public String pay(@PathVariable Long bookingId, @RequestParam String method, Authentication authentication,
                      HttpServletRequest request, RedirectAttributes redirect) {
        try {
            return "redirect:" + bookingService.startPayment(
                bookingId, authentication.getName(), method, request.getRemoteAddr());
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/booking/success/" + bookingId;
        }
    }

    @PostMapping("/bookings/{bookingId}/cancel")
    public String cancelBooking(@PathVariable Long bookingId, Authentication authentication,
                                RedirectAttributes redirect) {
        try {
            bookingService.cancelByGuest(bookingId, authentication.getName());
            redirect.addFlashAttribute("successMessage", "Đã hủy đặt phòng.");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/profile";
    }
}
