package com.homestay.booking;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class BookingRequest {
    @NotNull(message = "Vui lòng chọn ngày nhận phòng.")
    @FutureOrPresent(message = "Ngày nhận phòng không được ở trong quá khứ.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate checkInDate;
    @NotNull(message = "Vui lòng chọn ngày trả phòng.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate checkOutDate;
    @NotNull(message = "Vui lòng nhập số khách.")
    @Min(value = 1, message = "Số khách tối thiểu là 1.")
    private Integer guestCount;
    @NotBlank(message = "Vui lòng nhập họ tên.")
    @Size(max = 120, message = "Họ tên không được vượt quá 120 ký tự.")
    private String customerName;
    @NotBlank(message = "Vui lòng nhập số điện thoại.")
    @Pattern(regexp = "[0-9+() .-]{8,20}", message = "Số điện thoại không hợp lệ.")
    private String customerPhone;
    @Size(max = 1000, message = "Ghi chú không được vượt quá 1000 ký tự.")
    private String notes;

    public LocalDate getCheckInDate() { return checkInDate; }
    public void setCheckInDate(LocalDate value) { this.checkInDate = value; }
    public LocalDate getCheckOutDate() { return checkOutDate; }
    public void setCheckOutDate(LocalDate value) { this.checkOutDate = value; }
    public Integer getGuestCount() { return guestCount; }
    public void setGuestCount(Integer value) { this.guestCount = value; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String value) { this.customerName = value; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String value) { this.customerPhone = value; }
    public String getNotes() { return notes; }
    public void setNotes(String value) { this.notes = value; }
}
