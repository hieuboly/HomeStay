# StayNest (HomeStay)

Website đặt phòng homestay: tìm phòng, đặt phòng, thanh toán trực tuyến và quản trị.

## Kiến trúc: Modular Monolith

**Dự án dùng kiến trúc Modular Monolith (nguyên khối chia module), kết hợp kiến trúc phân lớp bên trong module và giao tiếp bằng event ở những chỗ cần tách rời.**

- **Monolith:** toàn bộ hệ thống là một ứng dụng Spring Boot, chạy trong một tiến trình và dùng một database MySQL.
- **Modular:** code chia theo nghiệp vụ (`account`, `room`, `booking`, `payment`, `notification`), không chia theo kiểu `controller/`, `service/`, `repository/` cho cả dự án.
- **Ranh giới được kiểm tra tự động:** `ModularityTest` dùng Spring Modulith, sẽ báo lỗi nếu các module phụ thuộc vòng hoặc dùng phần nội bộ của nhau.

### Công nghệ

| Thành phần | Công nghệ |
|---|---|
| Backend | Java 25, Spring Boot 4.1, Spring Modulith 2.1 |
| Giao diện | Thymeleaf (render phía server), CSS, JavaScript |
| Dữ liệu | MySQL 8, Spring Data JPA, Flyway |
| Bảo mật | Spring Security, BCrypt, đăng nhập Google (OAuth 2.0 / OpenID Connect) |
| Thanh toán | VNPay, cổng giả lập để demo |

### Sơ đồ tổng thể

```mermaid
flowchart LR
    Browser[Trình duyệt] --> App[Ứng dụng Spring Boot]
    App --> DB[(MySQL)]
    App <--> Google[Google OAuth]
    App <--> VNPay
    App --> SMTP[Máy chủ email]
```

### Các module

Mũi tên `A --> B` nghĩa là code của A phụ thuộc vào B.

```mermaid
flowchart TD
    web --> account
    web --> room
    web --> booking
    web --> payment
    booking --> account
    booking --> room
    booking --> payment
    notification -- nghe event --> booking
```

| Module | Nhiệm vụ |
|---|---|
| `account` | Đăng ký, đăng nhập bằng mật khẩu hoặc Google, vai trò USER/ADMIN |
| `room` | Homestay, phòng, tìm kiếm |
| `booking` | Phần lõi: đặt, xác nhận, hủy, hết hạn |
| `payment` | Thanh toán và theo dõi hoàn tiền |
| `notification` | Gửi email, gửi lại khi lỗi |
| `web` | Các trang ghép dữ liệu từ nhiều module: trang chủ, quản trị, hồ sơ |
| `shared` | Phần dùng chung: cấu hình bảo mật, exception, đồng hồ hệ thống |

`shared` không vẽ trong sơ đồ cho gọn: mọi module trừ `notification` đều dùng nó.

### Phân lớp bên trong module

```
Controller  →  Service  →  Repository  →  MySQL
(HTTP)         (nghiệp vụ,  (truy vấn)
                transaction)
```

Repository để package-private, nên module khác phải đi qua Service chứ không truy vấn thẳng được.

### Các mẫu thiết kế

| Mẫu | Ở đâu | Lý do |
|---|---|---|
| Dependency Inversion | `RoomAvailability` thuộc `room`, `booking` cài đặt | `room` biết phòng nào bận mà không phụ thuộc ngược vào `booking` |
| Strategy + Adapter | `PaymentGateway`, `VnPayGateway`, `DemoGateway` | Thêm cổng thanh toán mà không sửa `booking` |
| Event đồng bộ | `PaymentCompleted` | Ghi nhận tiền và cập nhật booking trong cùng một transaction |
| Event bất đồng bộ + Outbox | `BookingStatusChanged` | Lỗi gửi email không làm hỏng booking, email được gửi lại sau |
| Domain policy | `BookingPolicy` | Quy tắc đặt phòng test được mà không cần Spring hay database |

### Luồng đặt phòng và thanh toán

```mermaid
sequenceDiagram
    actor Khach as Khách
    participant B as booking
    participant P as payment
    participant V as VNPay
    participant N as notification
    Khach->>B: Đặt phòng
    B->>B: Khóa phòng, kiểm tra trùng lịch, lưu PENDING
    Khach->>B: Thanh toán
    B->>P: Tạo giao dịch
    P-->>Khach: Chuyển sang trang VNPay
    Khach->>V: Trả tiền
    V->>P: Báo kết quả có chữ ký
    P->>B: PaymentCompleted (cùng transaction)
    B->>B: CONFIRMED
    B-->>N: BookingStatusChanged (sau khi commit)
    N-->>Khach: Email xác nhận
```

- **Chống đặt trùng:** khóa dòng phòng (`SELECT ... FOR UPDATE`) trước khi kiểm tra lịch, nên hai người không thể cùng đặt một phòng trong cùng thời gian.
- **Chống chiếm phòng:** đơn chưa xác nhận tự hết hạn sau 2 giờ, mỗi người tối đa 3 đơn chờ, mỗi đơn tối đa 30 đêm.
- **Thanh toán báo lặp:** cùng một kết quả chỉ được ghi nhận một lần. Tiền đến khi đơn đã hủy, hết hạn hoặc đã trả rồi thì chuyển sang chờ hoàn tiền.

Trạng thái của một đơn đặt phòng:

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> CONFIRMED: trả tiền hoặc admin xác nhận
    PENDING --> CANCELLED: hủy
    PENDING --> EXPIRED: quá 2 giờ
    CONFIRMED --> CANCELLED: hủy
```

### Vì sao chọn Modular Monolith?

| Lựa chọn | Đánh giá |
|---|---|
| Monolith phân lớp truyền thống | Đơn giản, nhưng khi lớn lên các nghiệp vụ dễ dính chặt vào nhau |
| **Modular Monolith** | **Triển khai đơn giản, một transaction đủ giữ nhất quán giữa đặt phòng và thanh toán, ranh giới vẫn rõ** |
| Microservices | Mở rộng từng phần độc lập, nhưng cần Saga và nhiều hạ tầng, quá mức với nhóm 2 người |

**Đánh đổi:** không mở rộng riêng từng module được. `booking` còn liên kết trực tiếp với bảng của `room` và `account`, nên muốn tách thành service riêng sẽ phải sửa phần này. `notification` dễ tách nhất vì chỉ nhận event.

## Chạy dự án

Cần JDK 25 và MySQL 8.

1. Sao chép `.env.example` thành `.env`, tạo database và user theo hướng dẫn ở đầu file, rồi điền mật khẩu.
2. Chạy ứng dụng (macOS/Linux dùng `./mvnw`):
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
3. Mở http://localhost:8080. Flyway tự tạo bảng khi khởi động.

Tài khoản `admin` được tạo ở lần chạy đầu nếu đã đặt `HOMESTAY_ADMIN_PASSWORD`. Google, VNPay và email là tùy chọn: để trống thì tính năng đó tự tắt.

## Chạy test

```powershell
.\mvnw.cmd test
```

Test cần database `homestay_test` và sẽ **xóa dữ liệu** trong đó. Chỉ kiểm tra ranh giới module (không cần database):

```powershell
.\mvnw.cmd test "-Dtest=ModularityTest"
```
