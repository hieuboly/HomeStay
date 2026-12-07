package com.homestay.account;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Tạo tài khoản admin lần đầu nếu HOMESTAY_ADMIN_PASSWORD được đặt. */
@Component
class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;

    AdminSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder,
                @Value("${app.seed.admin-password:}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (!adminPassword.isBlank() && userRepository.findByUsername("admin").isEmpty()) {
            userRepository.save(User.builder()
                .username("admin")
                .email("admin@staynest.vn")
                .password(passwordEncoder.encode(adminPassword))
                .role(Role.ADMIN)
                .build());
        }
    }
}
