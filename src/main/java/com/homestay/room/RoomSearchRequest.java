package com.homestay.room;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;

public class RoomSearchRequest {
    private String city;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate checkInDate;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate checkOutDate;
    private Integer guestCount;

    /** Ngày và số khách dạng query string, để giữ lại khi chuyển sang trang homestay hoặc đặt phòng. */
    public String getStayQuery() {
        UriComponentsBuilder query = UriComponentsBuilder.newInstance();
        if (checkInDate != null && checkOutDate != null) {
            query.queryParam("checkInDate", checkInDate).queryParam("checkOutDate", checkOutDate);
        }
        if (guestCount != null) {
            query.queryParam("guestCount", guestCount);
        }
        return query.toUriString();
    }

    public String getCity() { return city; }
    public void setCity(String value) { this.city = value; }
    public LocalDate getCheckInDate() { return checkInDate; }
    public void setCheckInDate(LocalDate value) { this.checkInDate = value; }
    public LocalDate getCheckOutDate() { return checkOutDate; }
    public void setCheckOutDate(LocalDate value) { this.checkOutDate = value; }
    public Integer getGuestCount() { return guestCount; }
    public void setGuestCount(Integer value) { this.guestCount = value; }
}
