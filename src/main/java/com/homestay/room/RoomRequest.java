package com.homestay.room;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class RoomRequest {
    @NotBlank(message = "Vui lòng nhập tiêu đề phòng.")
    @Size(max = 150, message = "Tiêu đề không được vượt quá 150 ký tự.")
    private String title;
    @NotNull(message = "Vui lòng chọn homestay.")
    private Long homestayId;
    @NotNull(message = "Vui lòng nhập giá mỗi đêm.")
    @DecimalMin(value = "0.01", message = "Giá mỗi đêm phải lớn hơn 0.")
    @Digits(integer = 10, fraction = 2, message = "Giá mỗi đêm không hợp lệ.")
    private BigDecimal pricePerNight;
    @NotNull(message = "Vui lòng nhập sức chứa.")
    @Min(value = 1, message = "Sức chứa tối thiểu là 1 khách.")
    private Integer maxGuests;
    @NotNull(message = "Vui lòng nhập số phòng ngủ.")
    @Min(value = 0, message = "Số phòng ngủ không thể âm.")
    private Integer bedrooms;
    @NotNull(message = "Vui lòng nhập số phòng tắm.")
    @Min(value = 0, message = "Số phòng tắm không thể âm.")
    private Integer bathrooms;
    @Size(max = 1000, message = "Mô tả không được vượt quá 1000 ký tự.")
    private String description;
    @NotBlank(message = "Vui lòng nhập đường dẫn ảnh.")
    @Size(max = 1000, message = "Đường dẫn ảnh không được vượt quá 1000 ký tự.")
    private String imageUrl;

    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }
    public Long getHomestayId() { return homestayId; }
    public void setHomestayId(Long value) { this.homestayId = value; }
    public BigDecimal getPricePerNight() { return pricePerNight; }
    public void setPricePerNight(BigDecimal value) { this.pricePerNight = value; }
    public Integer getMaxGuests() { return maxGuests; }
    public void setMaxGuests(Integer value) { this.maxGuests = value; }
    public Integer getBedrooms() { return bedrooms; }
    public void setBedrooms(Integer value) { this.bedrooms = value; }
    public Integer getBathrooms() { return bathrooms; }
    public void setBathrooms(Integer value) { this.bathrooms = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String value) { this.imageUrl = value; }

    /** Điền sẵn form sửa. */
    public static RoomRequest from(Room room) {
        RoomRequest request = new RoomRequest();
        request.setHomestayId(room.getHomestay().getId());
        request.setTitle(room.getTitle());
        request.setPricePerNight(room.getPricePerNight());
        request.setMaxGuests(room.getMaxGuests());
        request.setBedrooms(room.getBedrooms());
        request.setBathrooms(room.getBathrooms());
        request.setDescription(room.getDescription());
        request.setImageUrl(room.getImageUrl());
        return request;
    }
}
