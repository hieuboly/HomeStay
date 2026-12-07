package com.homestay.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegistrationRequest {
    @NotBlank(message = "Vui lòng nhập tên đăng nhập.")
    @Size(min = 3, max = 50, message = "Tên đăng nhập cần từ 3 đến 50 ký tự.")
    private String username;

    @NotBlank(message = "Vui lòng nhập email.")
    @Email(message = "Email không hợp lệ.")
    @Size(max = 254, message = "Email quá dài.")
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu.")
    @Size(min = 8, max = 72, message = "Mật khẩu cần từ 8 đến 72 ký tự.")
    private String password;

    public String getUsername() { return username; }
    public void setUsername(String value) { this.username = value == null ? null : value.trim(); }
    public String getEmail() { return email; }
    public void setEmail(String value) { this.email = value == null ? null : value.trim(); }
    public String getPassword() { return password; }
    public void setPassword(String value) { this.password = value; }
}
