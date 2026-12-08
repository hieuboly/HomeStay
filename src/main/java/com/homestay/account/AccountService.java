package com.homestay.account;

import com.homestay.shared.BusinessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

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

    /** Tìm tài khoản theo mã Google, tạo mới ở lần đăng nhập đầu tiên. */
    @Transactional
    User loginWithGoogle(String googleId, String googleEmail) {
        return userRepository.findByGoogleId(googleId).orElseGet(() -> {
            String email = googleEmail.toLowerCase(Locale.ROOT);
            // Không tự gộp: email đăng ký bằng mật khẩu chưa được xác minh, có thể do người khác đăng ký trước.
            if (userRepository.findByEmail(email).isPresent()) {
                throw new BusinessException("Email đã được đăng ký bằng mật khẩu.");
            }
            return userRepository.save(User.builder()
                .username("google_" + UUID.randomUUID().toString().replace("-", ""))
                .email(email)
                // Mật khẩu ngẫu nhiên không ai biết, nên không đăng nhập bằng form được.
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .googleId(googleId)
                .role(Role.USER)
                .build());
        });
    }

    /** Khóa tài khoản đến hết transaction của nơi gọi, để các lượt đặt của cùng một người chạy lần lượt. */
    @Transactional(propagation = Propagation.MANDATORY)
    public User lockUser(String username) {
        return userRepository.findByUsernameForUpdate(username)
            .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
    }

    @Transactional(readOnly = true)
    public User getUser(String username) {
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
    }

}
