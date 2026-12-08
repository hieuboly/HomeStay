-- Mã định danh (sub) của tài khoản Google; NULL với tài khoản đăng ký bằng mật khẩu.
ALTER TABLE users ADD COLUMN google_id VARCHAR(255) NULL,
    ADD CONSTRAINT uk_users_google_id UNIQUE (google_id);
