package com.homestay.room;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class HomestayRequest {
    @NotBlank(message = "Vui lòng nhập tên homestay.")
    @Size(max = 150, message = "Tên homestay không được vượt quá 150 ký tự.")
    private String name;
    @NotBlank(message = "Vui lòng nhập thành phố.")
    @Size(max = 100, message = "Tên thành phố không được vượt quá 100 ký tự.")
    private String city;
    @NotBlank(message = "Vui lòng nhập địa chỉ.")
    @Size(max = 255, message = "Địa chỉ không được vượt quá 255 ký tự.")
    private String address;
    @NotNull(message = "Vui lòng nhập đánh giá.")
    @Min(value = 1, message = "Đánh giá tối thiểu là 1.")
    @Max(value = 5, message = "Đánh giá tối đa là 5.")
    private Integer rating;
    @Size(max = 1000, message = "Mô tả không được vượt quá 1000 ký tự.")
    private String description;
    @NotBlank(message = "Vui lòng nhập đường dẫn ảnh.")
    @Size(max = 1000, message = "Đường dẫn ảnh không được vượt quá 1000 ký tự.")
    private String imageUrl;

    /** Điền sẵn form sửa. */
    public static HomestayRequest from(Homestay homestay) {
        HomestayRequest request = new HomestayRequest();
        request.setName(homestay.getName());
        request.setCity(homestay.getCity());
        request.setAddress(homestay.getAddress());
        request.setRating(homestay.getRating());
        request.setDescription(homestay.getDescription());
        request.setImageUrl(homestay.getImageUrl());
        return request;
    }
}
