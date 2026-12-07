ALTER TABLE bookings ADD COLUMN paid_at DATETIME(6) NULL;

-- Không có khóa ngoại tới bookings: module payment chỉ giữ mã booking.
CREATE TABLE payments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    txn_ref VARCHAR(40) NOT NULL,
    booking_id BIGINT NOT NULL,
    gateway VARCHAR(20) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    gateway_transaction_no VARCHAR(100),
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_payments_txn_ref UNIQUE (txn_ref)
);
CREATE INDEX idx_payments_booking ON payments (booking_id);
CREATE INDEX idx_payments_status ON payments (status);

-- Outbox của Spring Modulith (schema v2): event được lưu cùng transaction nghiệp vụ.
CREATE TABLE EVENT_PUBLICATION (
    ID VARCHAR(36) NOT NULL,
    LISTENER_ID VARCHAR(512) NOT NULL,
    EVENT_TYPE VARCHAR(512) NOT NULL,
    SERIALIZED_EVENT VARCHAR(4000) NOT NULL,
    PUBLICATION_DATE TIMESTAMP(6) NOT NULL,
    COMPLETION_DATE TIMESTAMP(6) DEFAULT NULL NULL,
    STATUS VARCHAR(20),
    COMPLETION_ATTEMPTS INT,
    LAST_RESUBMISSION_DATE TIMESTAMP(6) DEFAULT NULL NULL,
    PRIMARY KEY (ID),
    INDEX EVENT_PUBLICATION_BY_COMPLETION_DATE_IDX (COMPLETION_DATE)
);
