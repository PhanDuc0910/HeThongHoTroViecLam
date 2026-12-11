# ViệcLàmAnSinh — Hệ thống Hỗ trợ Tìm kiếm và Quản lý Việc làm cho Người thất nghiệp

Ứng dụng Full-stack hỗ trợ kết nối việc làm cho người thất nghiệp, xây dựng bằng **Java Spring Boot 3.5 + Spring Security JWT (RBAC) + Spring Data JPA + MySQL + OpenPDF + Apache POI + Bootstrap 5 Mobile-First Web App**.

## 1. Tính năng nổi bật

- **Thuật toán Job Matching theo trọng số**:
  - Kỹ năng (`45%`, phân biệt kỹ năng bắt buộc & ưu tiên),
  - Khoảng cách địa lý bằng công thức **Haversine** (`30%`, theo bán kính gần nhà),
  - Mức lương kỳ vọng (`25%`),
  - Kèm **Tiêu chí lọc ứng viên tự động** cho Doanh nghiệp.
- **Gợi ý khóa học nghề (`courses`)** theo đúng kỹ năng còn thiếu của người thất nghiệp (ưu tiên hỗ trợ học nghề miễn phí qua BHTN).
- **Tạo CV tự động tải PDF tiếng Việt** (OpenPDF + font Unicode TTF).
- **Phân hệ Người thất nghiệp**: Mô phỏng xác thực CCCD 12 số / VNeID OTP, khai báo hồ sơ & tải minh chứng thất nghiệp, tìm/lọc việc gần nhà & không cần kinh nghiệm, ứng tuyển 1-click, theo dõi tiến trình 4 bước (`Đã gửi → Đã xem → Mời phỏng vấn → Được nhận/Từ chối`), nhắn tin nhà tuyển dụng, nhận thông báo.
- **Phân hệ Doanh nghiệp**: Đăng ký MST & tải Giấy phép kinh doanh chờ duyệt, đăng/sửa/đóng tin tuyển dụng kèm tiêu chí lọc tự động, xem/lọc ứng viên, cập nhật trạng thái đơn, đặt lịch phỏng vấn tự động gửi thông báo, tìm kiếm ứng viên chủ động & tải CV PDF.
- **Phân hệ Cán bộ quản lý (Admin)**: Kiểm duyệt tin tuyển dụng kèm **cảnh báo chống lừa đảo (Anti-Scam)**, xác thực doanh nghiệp, xác minh trạng thái thất nghiệp, khóa/mở tài khoản, **5 biểu đồ thống kê Chart.js** (độ tuổi, giới tính, khu vực, ngành nghề, tỷ lệ kết nối thành công) và **Xuất báo cáo Excel (`.xlsx`) & PDF (`.pdf`)**.

## 2. Yêu cầu môi trường & Cài đặt nhanh (XAMPP MySQL)

- **JDK**: Java 21 hoặc Java 25 LTS.
- **MySQL / MariaDB**: XAMPP mặc định (`localhost:3306`, user `root`, mật khẩu rỗng).

### Bước 1: Khởi động MySQL (XAMPP)
Bật dịch vụ **MySQL** trong XAMPP Control Panel.

### Bước 2: Nạp CSDL (Tùy chọn — hệ thống cũng hỗ trợ tự động khởi tạo!)
- **Cách 1 (Khuyến nghị)**: Import lần lượt [database/schema.sql](database/schema.sql) và [database/seed.sql](database/seed.sql) vào phpMyAdmin hoặc MySQL CLI.
- **Cách 2 (Tự động)**: Chạy thẳng ứng dụng Spring Boot — nhờ tham số `createDatabaseIfNotExist=true` trong `application.yml` và `DatabaseSeedRunner`, hệ thống tự tạo database `unemployment_support_db` và nạp dữ liệu mẫu từ `database/seed.sql` nếu CSDL đang trống.

### Bước 3: Chạy ứng dụng
```powershell
.\mvnw.cmd spring-boot:run
```

Truy cập:
- **Ứng dụng Web**: `http://localhost:8080`
- **Tài liệu Swagger API**: `http://localhost:8080/swagger-ui.html`

## 3. Tài khoản Demo có sẵn

| Vai trò | Email đăng nhập | Mật khẩu | Ghi chú |
|---|---|---|---|
| **Cán bộ quản lý (Admin)** | `admin@vieclamansinh.vn` | `Admin@123` | Kiểm duyệt tin, xác thực DN/TN, biểu đồ & xuất Excel/PDF |
| **Người thất nghiệp (Đã xác minh)** | `nguyenvanan@gmail.com` | `123456` | Đã xác thực VNeID & BHTN, có gợi ý % Matching & khóa học nghề |
| **Người thất nghiệp (Chờ duyệt)** | `tranthibinh@gmail.com` | `123456` | Chờ Admin xác minh minh chứng thất nghiệp |
| **Doanh nghiệp (Đã xác thực)** | `hr@logivina.vn` | `123456` | Có tin tuyển dụng, ứng viên, lịch phỏng vấn & tin nhắn mẫu |
| **Doanh nghiệp (Chờ xác thực)** | `tuyendung@saigonfood.vn` | `123456` | Chờ Admin duyệt Giấy phép kinh doanh |
