package com.homestay.service;

import com.homestay.domain.Role;
import com.homestay.dto.RegistrationRequest;
import com.homestay.entity.User;
import com.homestay.exception.BusinessException;
import com.homestay.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AccountService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegistrationRequest request) {
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new BusinessException("Tên đăng nhập đã tồn tại.");
        }
        String email = request.getEmail().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmail(email).isPresent()) {
            throw new BusinessException("Email đã được sử dụng.");
        }
        // BCrypt giới hạn 72 byte, trong khi ký tự có dấu chiếm 2-3 byte.
        if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException("Mật khẩu quá dài.");
        }
        User user = User.builder()
            .username(request.getUsername())
            .email(email)
            .password(passwordEncoder.encode(request.getPassword()))
            .role(Role.USER)
            .build();
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Hai người đăng ký cùng tên/email tại cùng thời điểm.
            throw new BusinessException("Tên đăng nhập hoặc email đã được sử dụng.");
        }
    }

    @Transactional(readOnly = true)
    public User getUser(String username) {
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
    }

}
