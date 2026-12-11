# KẾ HOẠCH KIẾN TRÚC & TRIỂN KHAI DỰ ÁN
## Hệ thống Hỗ trợ Tìm kiếm và Quản lý Việc làm cho Người thất nghiệp (**ViệcLàmAnSinh**)

---

## 1. Tổng quan & Quyết định Kiến trúc (Architecture Decisions)

### 1.1. Mục tiêu hệ thống
Xây dựng nền tảng web hoàn chỉnh giúp kết nối **Người thất nghiệp** (đặc biệt là nhóm lao động phổ thông, công nhân mất việc) với **Doanh nghiệp tuyển dụng uy tín**, dưới sự kiểm duyệt, xác minh và thống kê điều phối của **Cán bộ quản lý nhà nước / Trung tâm Dịch vụ việc làm**.

### 1.2. Ngăn xếp công nghệ (Tech Stack) & Lý do lựa chọn
| Thành phần | Công nghệ lựa chọn | Lý do kiến trúc (tối ưu cho triển khai & môi trường thực tế) |
|---|---|---|
| **Runtime & Build** | Java 21 bytecode trên **JDK 25 LTS** (đã cài sẵn) + **Maven Wrapper (`mvnw.cmd`)** | Chạy trực tiếp trên máy hiện tại không cần cài Maven toàn cục; sử dụng Java `record` cho DTO giúp code gọn sạch, tránh xung đột annotation processor trên JDK 25. |
| **Backend Framework** | **Spring Boot 3.5.x** (Web, Data JPA, Validation, Security) | Chuẩn doanh nghiệp, ổn định, tích hợp chặt chẽ Spring Security 6 và Hibernate 6. |
| **Xác thực & Phân quyền** | **Spring Security 6 + JWT (`jjwt 0.12.6`) + BCrypt** | Stateless RESTful API, phân quyền RBAC nghiêm ngặt theo 3 vai trò (`ROLE_JOB_SEEKER`, `ROLE_EMPLOYER`, `ROLE_ADMIN`) và kiểm tra trạng thái tài khoản (`ACTIVE`/`LOCKED`) trên mỗi request. |
| **Cơ sở dữ liệu** | **MySQL 8.x / MariaDB (XAMPP)** + `schema.sql` & `seed.sql` | Sử dụng bảng mã `utf8mb4` + collation `utf8mb4_unicode_ci` và engine `InnoDB` để chạy trơn tru trên cả MySQL 8 lẫn XAMPP MariaDB. |
| **Xuất PDF tiếng Việt** | **OpenPDF (`com.github.librepdf:openpdf`)** + Font Unicode TTF nhúng sẵn | Đảm bảo hiển thị 100% dấu tiếng Việt sắc nét cho cả **CV tự động** và **Báo cáo thống kê PDF** (khắc phục lỗi mất dấu của font mặc định). |
| **Xuất báo cáo Excel** | **Apache POI (`poi-ooxml`)** | Xuất file `.xlsx` nhiều sheet có định dạng bảng biểu, tiêu đề, tổng hợp tỷ lệ kết nối thành công. |
| **Tài liệu API** | **Springdoc OpenAPI 3 (Swagger UI)** | Kiểm thử nhanh toàn bộ REST API tại `/swagger-ui.html`. |
| **Frontend Web** | **HTML5 + CSS3 + Bootstrap 5.3 + Bootstrap Icons + Chart.js + Modular ES6 Vanilla JS** (phục vụ trực tiếp từ Spring Boot `static/`) | **Tối ưu nhất cho lao động phổ thông**: tải cực nhanh trên mạng di động, không cần bước build Node phức tạp, chạy 1 lệnh duy nhất ở `http://localhost:8080`, giao tiếp 100% qua REST API + JWT, tách riêng rõ ràng từng phân hệ. |

### 1.3. Sơ đồ Kiến trúc tổng thể

```mermaid
flowchart LR
    subgraph Client["Web Client (Responsive Mobile-First)"]
        UI1["Trang chủ & Tìm việc<br/>(index.html)"]
        UI2["Cổng Người thất nghiệp<br/>(seeker.html)"]
        UI3["Cổng Doanh nghiệp<br/>(employer.html)"]
        UI4["Cổng Cán bộ quản lý<br/>(admin.html + Chart.js)"]
    end

    subgraph Security["Spring Security + JWT RBAC"]
        JWT["JwtAuthenticationFilter<br/>Kiểm tra Token & Trạng thái ACTIVE"]
    end

    subgraph Backend["Spring Boot RESTful API (/api/v1)"]
        CTRL["REST Controllers<br/>Auth / Public / Seeker / Employer / Admin / Chat / Notify"]
        MATCH["JobMatchingService<br/>(Kỹ năng 45% + Haversine 30% + Lương 25%)"]
        COURSE["CourseRecommendationService<br/>(Gợi ý học nghề theo kỹ năng thiếu)"]
        VNEID["VneidMockService & AntiScamService"]
        EXPORT["CvPdfService (OpenPDF)<br/>ReportExportService (POI + OpenPDF)"]
        CORE["Core Business Services<br/>(Profile, Job, Application, Interview, Chat, Notify)"]
    end

    subgraph Storage["Lưu trữ dữ liệu"]
        DB[("MySQL Database<br/>15 bảng chuẩn hóa")]
        FS["Local File Storage (./uploads)<br/>Minh chứng thất nghiệp & GPKD"]
    end

    UI1 & UI2 & UI3 & UI4 -->|JSON + Bearer JWT| JWT
    JWT --> CTRL
    CTRL --> CORE & MATCH & COURSE & VNEID & EXPORT
    CORE & MATCH & COURSE & EXPORT --> DB
    CORE --> FS
```

---

## 2. Cấu trúc Thư mục Dự án

```text
Hệ thống hỗ trợ người thất nghiệp/
├── PLAN.md                                   # Kế hoạch thiết kế & triển khai (file này)
├── README.md                                 # Hướng dẫn cài đặt, nạp SQL và danh sách tài khoản demo
├── pom.xml                                   # Quản lý dependencies Spring Boot & plugins
├── mvnw / mvnw.cmd & .mvn/                   # Maven Wrapper chạy trực tiếp không cần cài Maven
├── database/
│   ├── schema.sql                            # DDL tạo CSDL & 15 bảng chuẩn hóa + Indexes
│   └── seed.sql                              # Dữ liệu mẫu tiếng Việt phong phú sẵn sàng demo
├── uploads/                                  # Thư mục lưu ảnh/PDF minh chứng thất nghiệp & GPKD
└── src/
    ├── main/
    │   ├── java/vn/ansinh/jobsupport/
    │   │   ├── JobSupportApplication.java
    │   │   ├── config/
    │   │   │   ├── SecurityConfig.java       # Cấu hình RBAC, JWT filter, CORS, BCrypt
    │   │   │   ├── WebMvcConfig.java         # Cấu hình static resources
    │   │   │   ├── OpenApiConfig.java        # Swagger UI kèm nút Authorize JWT
    │   │   │   └── MatchingProperties.java   # Trọng số Job Matching cấu hình qua YAML
    │   │   ├── security/
    │   │   │   ├── JwtTokenProvider.java
    │   │   │   ├── JwtAuthenticationFilter.java
    │   │   │   ├── CustomUserDetails.java
    │   │   │   └── CustomUserDetailsService.java
    │   │   ├── common/
    │   │   │   ├── ApiResponse.java          # Khung JSON thống nhất (success, message, data)
    │   │   │   ├── PageResponse.java
    │   │   │   ├── BusinessException.java
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   └── GlobalExceptionHandler.java
    │   │   ├── entity/                       # 15 JPA Entities + các Enum nghiệp vụ
    │   │   ├── repository/                   # Spring Data JPA Repositories & Query thống kê
    │   │   ├── dto/                          # Request / Response Java Records phân theo module
    │   │   │   ├── auth/
    │   │   │   ├── seeker/
    │   │   │   ├── employer/
    │   │   │   ├── admin/
    │   │   │   └── common/
    │   │   ├── service/
    │   │   │   ├── AuthService.java
    │   │   │   ├── VneidMockService.java     # Kiểm tra cấu trúc CCCD 12 số & sinh OTP VNeID mẫu
    │   │   │   ├── FileStorageService.java   # Lưu trữ an toàn minh chứng thất nghiệp & GPKD
    │   │   │   ├── JobMatchingService.java   # Thuật toán chấm điểm phù hợp & lọc tiêu chí tự động
    │   │   │   ├── CourseRecommendationService.java
    │   │   │   ├── AntiScamService.java      # Rà soát tự động dấu hiệu tin tuyển dụng lừa đảo
    │   │   │   ├── CvPdfService.java         # Sinh file CV PDF tiếng Việt
    │   │   │   ├── ReportExportService.java  # Xuất báo cáo Excel (.xlsx) & PDF (.pdf)
    │   │   │   ├── SeekerService.java
    │   │   │   ├── EmployerService.java
    │   │   │   ├── JobService.java
    │   │   │   ├── ApplicationService.java
    │   │   │   ├── InterviewService.java
    │   │   │   ├── MessageService.java
    │   │   │   ├── NotificationService.java
    │   │   │   └── AdminService.java
    │   │   └── controller/
    │   │       ├── AuthController.java
    │   │       ├── PublicCatalogController.java
    │   │       ├── FileController.java
    │   │       ├── SeekerController.java
    │   │       ├── EmployerController.java
    │   │       ├── MessageController.java
    │   │       ├── NotificationController.java
    │   │       └── AdminController.java
    │   └── resources/
    │       ├── application.yml               # Cấu hình MySQL, JWT, Upload, Matching weights
    │       ├── application-test.yml          # Cấu hình H2 MySQL-mode cho test tự động
    │       ├── fonts/                        # Font TTF hỗ trợ đầy đủ tiếng Việt cho OpenPDF
    │       └── static/
    │           ├── index.html                # Trang chủ & Tìm việc công khai
    │           ├── auth.html                 # Đăng nhập & Đăng ký (CCCD/VNeID, Doanh nghiệp)
    │           ├── seeker.html               # Phân hệ Người thất nghiệp
    │           ├── employer.html             # Phân hệ Doanh nghiệp
    │           ├── admin.html                # Phân hệ Cán bộ quản lý
    │           └── assets/
    │               ├── css/app.css           # Thiết kế tối giản, dễ đọc, mobile bottom-nav
    │               └── js/
    │                   ├── api.js            # REST client tự gắn JWT, hỗ trợ upload & tải PDF/Excel
    │                   ├── auth.js           # Quản lý phiên JWT & bảo vệ trang theo Role
    │                   ├── locations.js      # Danh mục Tỉnh/Quận Việt Nam + tọa độ (lat, lng)
    │                   ├── ui.js             # Toast, Modal, Badge, Notification bell, định dạng VNĐ
    │                   ├── home.js
    │                   ├── seeker.js
    │                   ├── employer.js
    │                   └── admin.js
    └── test/
        └── java/vn/ansinh/jobsupport/
            ├── JobMatchingServiceTest.java
            ├── CourseRecommendationServiceTest.java
            ├── ReportAndCvExportTest.java
            └── SecurityAndApiIntegrationTest.java
```

---

## 3. Thiết kế Cơ sở dữ liệu (MySQL — 15 Bảng chuẩn hóa 3NF)

### 3.1. Sơ đồ Quan hệ Thực thể (ERD)

```mermaid
erDiagram
    users ||--o| job_seeker_profiles : "has profile"
    users ||--o| employer_profiles : "owns company"
    users ||--o{ notifications : "receives"
    users ||--o{ messages : "sends / receives"

    industries ||--o{ job_seeker_profiles : "desired industry"
    industries ||--o{ employer_profiles : "company sector"
    industries ||--o{ job_postings : "job category"

    job_seeker_profiles ||--o{ seeker_skills : "possesses"
    skills ||--o{ seeker_skills : "assigned to"

    employer_profiles ||--o{ job_postings : "publishes"
    job_postings ||--o{ job_skills : "requires"
    skills ||--o{ job_skills : "required by"

    job_postings ||--o{ applications : "receives"
    job_seeker_profiles ||--o{ applications : "submits"
    applications ||--o{ interviews : "schedules"
    applications ||--o{ messages : "context for"

    courses ||--o{ course_skills : "teaches"
    skills ||--o{ course_skills : "covered by"
    courses ||--o{ course_enrollments : "has"
    job_seeker_profiles ||--o{ course_enrollments : "enrolls in"
```

### 3.2. Mô tả chi tiết 15 bảng trong `database/schema.sql`

1. **`users`** — Tài khoản hệ thống dùng chung cho 3 vai trò
   - `id` (PK), `email` (UK), `phone` (UK), `password_hash`, `full_name`, `role` (`JOB_SEEKER`, `EMPLOYER`, `ADMIN`), `status` (`ACTIVE`, `LOCKED`), `lock_reason`, `avatar_url`, `created_at`, `updated_at`.
2. **`industries`** — Danh mục ngành nghề
   - `id` (PK), `code` (UK), `name`, `description`.
3. **`skills`** — Danh mục kỹ năng nghề chuẩn hóa
   - `id` (PK), `name` (UK), `category` (Kỹ thuật, Kho vận, Dịch vụ, Văn phòng, Phổ thông), `description`.
4. **`job_seeker_profiles`** — Hồ sơ người thất nghiệp & xác minh
   - `id` (PK), `user_id` (UK, FK -> `users`), `cccd_number` (UK, 12 chữ số), `vneid_verified` (BOOLEAN), `vneid_verified_at`, `date_of_birth`, `gender` (`MALE`, `FEMALE`, `OTHER`), `province`, `district`, `ward`, `address_detail`, `latitude` (`DECIMAL(10,7)`), `longitude` (`DECIMAL(10,7)`), `education_level` (`NONE`, `PRIMARY`, `SECONDARY`, `HIGH_SCHOOL`, `VOCATIONAL`, `COLLEGE`, `UNIVERSITY`), `experience_months`, `desired_industry_id` (FK -> `industries`), `desired_job_title`, `expected_salary_min` (VNĐ/tháng), `desired_radius_km` (mặc định `15`), `bio`, `work_history_json` (JSON danh sách công việc cũ & chứng chỉ dùng sinh CV PDF), `unemployment_start_date`, `unemployment_reason`, `receiving_bhtn` (BOOLEAN), `unemployment_proof_url`, `verification_status` (`UNSUBMITTED`, `PENDING`, `VERIFIED`, `REJECTED`), `verification_note`, `verified_by` (FK -> `users`), `verified_at`, `is_seeking_job`, `updated_at`.
5. **`seeker_skills`** — Kỹ năng của người thất nghiệp
   - `seeker_profile_id` (PK, FK), `skill_id` (PK, FK), `proficiency_level` (`BASIC`, `INTERMEDIATE`, `ADVANCED`).
6. **`employer_profiles`** — Hồ sơ doanh nghiệp & giấy phép
   - `id` (PK), `user_id` (UK, FK -> `users`), `company_name`, `tax_code` (UK, MST 10–13 ký tự), `business_license_url`, `industry_id` (FK -> `industries`), `company_size`, `contact_person`, `contact_phone`, `website`, `province`, `district`, `address_detail`, `latitude`, `longitude`, `description`, `verification_status` (`PENDING`, `VERIFIED`, `REJECTED`), `verification_note`, `verified_by` (FK -> `users`), `verified_at`, `updated_at`.
7. **`job_postings`** — Tin tuyển dụng & tiêu chí lọc tự động
   - `id` (PK), `employer_id` (FK -> `employer_profiles`), `industry_id` (FK -> `industries`), `title`, `description`, `requirements`, `benefits`, `employment_type` (`FULL_TIME`, `PART_TIME`, `SEASONAL`, `SHIFT`), `salary_min`, `salary_max`, `salary_negotiable`, `positions_count`, `province`, `district`, `work_address`, `latitude`, `longitude`, `no_experience_required` (BOOLEAN), `min_experience_months`, `min_education_level`, `auto_filter_max_distance_km`, `auto_filter_min_match_score`, `require_verified_unemployment` (BOOLEAN), `deadline`, `status` (`PENDING_APPROVAL`, `APPROVED`, `REJECTED`, `CLOSED`), `moderation_note`, `scam_warning_flags`, `moderated_by` (FK -> `users`), `moderated_at`, `views_count`, `created_at`, `updated_at`.
8. **`job_skills`** — Kỹ năng yêu cầu của tin tuyển dụng
   - `job_id` (PK, FK), `skill_id` (PK, FK), `is_required` (BOOLEAN — `TRUE`: kỹ năng bắt buộc trọng số 2; `FALSE`: kỹ năng ưu tiên trọng số 1).
9. **`applications`** — Đơn ứng tuyển & snapshot kết quả Matching
   - `id` (PK), `job_id` (FK), `seeker_id` (FK -> `job_seeker_profiles`), `status` (`SUBMITTED`, `VIEWED`, `INTERVIEW`, `ACCEPTED`, `REJECTED`), `match_score`, `skill_score`, `distance_score`, `salary_score`, `distance_km`, `auto_filter_passed` (BOOLEAN), `auto_filter_summary`, `cover_note`, `employer_note`, `applied_at`, `updated_at`, UK `(job_id, seeker_id)`.
10. **`interviews`** — Lịch phỏng vấn
    - `id` (PK), `application_id` (FK -> `applications`), `scheduled_at`, `interview_type` (`IN_PERSON`, `ONLINE`, `PHONE`), `location_or_link`, `interviewer_name`, `interviewer_phone`, `notes`, `status` (`SCHEDULED`, `COMPLETED`, `CANCELLED`), `created_at`, `updated_at`.
11. **`messages`** — Nhắn tin trực tiếp Người lao động ↔ Doanh nghiệp
    - `id` (PK), `sender_id` (FK -> `users`), `receiver_id` (FK -> `users`), `application_id` (FK nullable -> `applications`), `content`, `is_read`, `created_at`.
12. **`notifications`** — Thông báo đẩy trong hệ thống
    - `id` (PK), `user_id` (FK -> `users`), `type` (`APPLICATION_STATUS`, `INTERVIEW_SCHEDULED`, `JOB_MODERATION`, `VERIFICATION`, `NEW_MESSAGE`, `SYSTEM`), `title`, `content`, `link_url`, `is_read`, `created_at`.
13. **`courses`** — Danh mục khóa học nghề gợi ý
    - `id` (PK), `title`, `provider_name`, `description`, `format` (`OFFLINE`, `ONLINE`, `HYBRID`), `province`, `address`, `duration_weeks`, `tuition_fee`, `is_bhtn_supported` (BOOLEAN — hỗ trợ học nghề miễn phí theo BHTN), `registration_url`, `is_active`, `created_at`.
14. **`course_skills`** — Ánh xạ khóa học ↔ kỹ năng đào tạo
    - `course_id` (PK, FK -> `courses`), `skill_id` (PK, FK -> `skills`).
15. **`course_enrollments`** — Lịch sử đăng ký học nghề của người thất nghiệp
    - `id` (PK), `course_id` (FK), `seeker_id` (FK), `status` (`REGISTERED`, `IN_PROGRESS`, `COMPLETED`), `enrolled_at`, UK `(course_id, seeker_id)`.

### 3.3. Dữ liệu mẫu tiếng Việt (`database/seed.sql`)
- **Tài khoản demo sẵn sàng đăng nhập ngay** (mật khẩu mã hóa BCrypt chuẩn):
  - **Cán bộ quản lý (Admin)**: `admin@vieclamansinh.vn` / `Admin@123`
  - **Người thất nghiệp (đã xác minh)**: `nguyenvanan@gmail.com` / `123456` (Công nhân cơ khí/kho tại Hà Nội, đã xác thực VNeID & minh chứng BHTN)
  - **Người thất nghiệp (chờ xác minh)**: `tranthibinh@gmail.com` / `123456` (Lao động phổ thông tại TP.HCM, đang chờ Admin duyệt minh chứng)
  - **Doanh nghiệp (đã xác thực)**: `hr@logivina.vn` / `123456` (Công ty TNHH Logistics Việt Nam — Hà Nội)
  - **Doanh nghiệp (chờ xác thực)**: `tuyendung@saigonfood.vn` / `123456` (Công ty Thực phẩm Sài Gòn — chờ Admin duyệt GPKD)
- **Tổng dữ liệu mẫu**: 12 hồ sơ người thất nghiệp (đủ các nhóm tuổi 19–56, giới tính Nam/Nữ, nhiều tỉnh thành), 6 doanh nghiệp, 10 ngành nghề, 20 kỹ năng thực tế, 14 tin tuyển dụng (10 đã duyệt, 3 chờ duyệt gồm 1 tin có dấu hiệu nghi vấn lừa đảo để test kiểm duyệt, 1 tin bị từ chối), 15 đơn ứng tuyển trải đủ 5 trạng thái (bao gồm các ca đã nhận việc để biểu đồ thống kê hiển thị ngay), 4 lịch phỏng vấn, 10 tin nhắn mẫu và 10 khóa học nghề hỗ trợ BHTN.

---

## 4. Thiết kế các Thuật toán & Cơ chế Cốt lõi

### 4.1. Thuật toán Job Matching theo trọng số (`JobMatchingService`)
Điểm phù hợp tổng hợp trên thang **0 – 100%** gồm 3 thành phần trọng số (có thể điều chỉnh trong `application.yml`):

$$S_{\text{total}} = 0.45 \cdot S_{\text{skill}} + 0.30 \cdot S_{\text{distance}} + 0.25 \cdot S_{\text{salary}}$$

1. **Điểm Kỹ năng ($S_{\text{skill}}$ — Trọng số 45%)**:
   - Tin tuyển dụng có tập kỹ năng $R$, trong đó kỹ năng bắt buộc (`is_required = true`) mang trọng số $\omega_s = 2$, kỹ năng ưu tiên mang trọng số $\omega_s = 1$.
   - Nếu tin lao động phổ thông không yêu cầu kỹ năng đặc thù ($R = \emptyset$): $S_{\text{skill}} = 100$.
   - Ngược lại:
     $$S_{\text{skill}} = 100 \times \frac{\sum_{s \in R \cap U} \omega_s}{\sum_{s \in R} \omega_s}$$
   - Đồng thời trích xuất danh sách `matchedSkills` và `missingSkills = R \ U` để hiển thị minh bạch cho người lao động và làm đầu vào cho gợi ý khóa học nghề.

2. **Điểm Khoảng cách địa lý ($S_{\text{distance}}$ — Trọng số 30%)**:
   - Tính khoảng cách thực tế $d$ (km) giữa tọa độ người lao động và nơi làm việc bằng **công thức Haversine**:
     $$d = 2 R_{\oplus} \arcsin\left(\sqrt{\sin^2\left(\frac{\Delta\phi}{2}\right) + \cos\phi_1 \cos\phi_2 \sin^2\left(\frac{\Delta\lambda}{2}\right)}\right), \quad R_{\oplus} = 6371\text{ km}$$
   - Gọi $d_{\max}$ là bán kính tìm việc mong muốn của người lao động (`desired_radius_km`, mặc định 15 km):
     - $d \le 3\text{ km} \Rightarrow S_{\text{distance}} = 100$
     - $3 < d \le d_{\max} \Rightarrow S_{\text{distance}} = 100 - 40 \times \frac{d - 3}{d_{\max} - 3}$ (giảm tuyến tính từ 100 về 60)
     - $d_{\max} < d \le 50\text{ km} \Rightarrow S_{\text{distance}} = 60 - 50 \times \frac{d - d_{\max}}{50 - d_{\max}}$ (giảm từ 60 về 10)
     - $d > 50\text{ km} \Rightarrow S_{\text{distance}} = \max(0,\; 10 - (d - 50) \times 0.2)$
   - Trường hợp thiếu tọa độ: đối chiếu cùng Tỉnh/Thành phố (65 điểm) hoặc khác tỉnh (20 điểm).

3. **Điểm Mức lương kỳ vọng ($S_{\text{salary}}$ — Trọng số 25%)**:
   - Gọi $E$ là mức lương tối thiểu kỳ vọng của ứng viên, $[J_{\min}, J_{\max}]$ là khoảng lương tin tuyển dụng:
     - Nếu tin ghi "Thỏa thuận" hoặc không khai báo: $S_{\text{salary}} = 75$.
     - Nếu ứng viên không đặt yêu cầu lương: $S_{\text{salary}} = 85$.
     - Nếu $J_{\min} \ge E$: $S_{\text{salary}} = 100$.
     - Nếu $J_{\min} < E \le J_{\max}$: $S_{\text{salary}} = 85 + 15 \times \frac{J_{\max} - E}{\max(1,\; J_{\max} - J_{\min})}$.
     - Nếu $J_{\max} < E$: $S_{\text{salary}} = \max\left(0,\; 85 \times \left(\frac{J_{\max}}{E}\right)^{1.5}\right)$.

4. **Kiểm tra Tiêu chí lọc tự động của Doanh nghiệp (`AutoFilter`)**:
   - Đánh giá tự động 5 điều kiện tùy chọn do Doanh nghiệp cài đặt trên từng tin: (1) Kinh nghiệm tối thiểu, (2) Trình độ học vấn tối thiểu, (3) Bán kính tối đa, (4) Điểm phù hợp tối thiểu, (5) Yêu cầu đã xác minh trạng thái thất nghiệp.
   - Trả về `autoFilterPassed` (`true`/`false`) cùng lý do chi tiết (VD: `"Đạt đủ tiêu chí lọc"` hoặc `"Chưa đạt: Khoảng cách 24.5km vượt giới hạn 15km"`).

### 4.2. Thuật toán Gợi ý Khóa học nghề theo Kỹ năng còn thiếu (`CourseRecommendationService`)
1. Xét tập các việc làm đang tuyển (`APPROVED`) phù hợp khu vực/ngành nghề mong muốn của người thất nghiệp (hoặc theo một tin tuyển dụng cụ thể đang xem).
2. Tổng hợp các kỹ năng có trong `job_skills` nhưng **chưa có** trong `seeker_skills`, tính tần suất nhu cầu (`demandCount`) của từng kỹ năng còn thiếu.
3. Truy vấn bảng `courses` kết nối `course_skills` chứa các kỹ năng còn thiếu đó; tính điểm ưu tiên dựa trên:
   - Số lượng kỹ năng còn thiếu được bổ sung,
   - Số việc làm sẽ tăng điểm / mở khóa thêm sau khi học,
   - Ưu tiên khóa học cùng tỉnh/thành hoặc hình thức Online và có **hỗ trợ học phí BHTN (`is_bhtn_supported = true`)**.
4. Trả về danh sách khóa học kèm lý do gợi ý rõ ràng (VD: *"Bổ sung kỹ năng Lái xe nâng — mở khóa thêm 3 việc làm gần bạn, hỗ trợ miễn phí qua BHTN"*).

### 4.3. Mô phỏng xác thực CCCD / VNeID & Chống lừa đảo (Anti-Scam)
- **Mô phỏng CCCD/VNeID (`VneidMockService`)**:
  - Kiểm tra đúng định dạng CCCD 12 chữ số của Việt Nam (3 số mã tỉnh `001–096`, số thứ 4 mã thế kỷ & giới tính `0–3`, 2 số năm sinh, 6 số ngẫu nhiên) và tự động gợi ý Giới tính + Năm sinh từ số CCCD.
  - Bước xác thực OTP VNeID: hệ thống sinh mã OTP 6 chữ số có hiệu lực 5 phút, trả về chế độ demo hiển thị trực tiếp mã OTP trên giao diện để người dùng xác nhận ngay mà không cần cổng SMS thật, sau đó cập nhật `vneid_verified = true`.
- **Rà soát chống lừa đảo (`AntiScamService`)**:
  - Khi doanh nghiệp gửi tin chờ duyệt, hệ thống tự động quét từ khóa rủi ro cao (*"đặt cọc"*, *"đóng phí"*, *"chuyển khoản trước"*, *"việc nhẹ lương cao"*, *"hoa hồng nạp tiền"*, *"không cần đến công ty"*) và phát hiện bất thường lương (*không yêu cầu kinh nghiệm nhưng lương > 30 triệu/tháng*).
  - Gắn cờ `scam_warning_flags` hiển thị cảnh báo đỏ nổi bật trên màn hình duyệt tin của Cán bộ quản lý để hỗ trợ ra quyết định duyệt/từ chối.

---

## 5. Thiết kế Hệ thống RESTful API & Phân quyền RBAC

| Nhóm API | Endpoint chính | Quyền RBAC | Chức năng |
|---|---|---|---|
| **Auth** | `POST /api/v1/auth/register/seeker`<br/>`POST /api/v1/auth/register/employer`<br/>`POST /api/v1/auth/login`<br/>`POST /api/v1/auth/vneid/request-otp`<br/>`POST /api/v1/auth/vneid/verify-otp`<br/>`GET /api/v1/auth/me` | Public (trừ `/me`, `/vneid/**`) | Đăng ký Người lao động / Doanh nghiệp, Đăng nhập trả JWT, Mô phỏng xác thực CCCD/VNeID, lấy thông tin phiên hiện tại. |
| **Public Catalog** | `GET /api/v1/public/jobs` (lọc từ khóa, ngành, tỉnh, bán kính lat/lng/radiusKm, `noExperienceRequired`, mức lương)<br/>`GET /api/v1/public/jobs/{id}`<br/>`GET /api/v1/public/industries`<br/>`GET /api/v1/public/skills`<br/>`GET /api/v1/public/courses` | Public (nếu có JWT Seeker sẽ tính kèm `%` Matching) | Tìm kiếm, lọc việc làm đã duyệt, xem danh mục ngành nghề, kỹ năng và khóa học nghề. |
| **Files** | `POST /api/v1/files/upload` (type: `UNEMPLOYMENT_PROOF` / `BUSINESS_LICENSE`)<br/>`GET /api/v1/files/{filename}` | Authenticated | Tải lên và xem ảnh/PDF minh chứng thất nghiệp & Giấy phép kinh doanh. |
| **Job Seeker** | `GET / PUT /api/v1/seeker/profile`<br/>`POST /api/v1/seeker/unemployment-proof`<br/>`GET /api/v1/seeker/jobs/recommended`<br/>`POST /api/v1/seeker/applications` (1-click apply)<br/>`GET /api/v1/seeker/applications`<br/>`GET /api/v1/seeker/cv/preview`<br/>`GET /api/v1/seeker/cv/pdf` (tải PDF)<br/>`GET /api/v1/seeker/courses/recommended`<br/>`POST /api/v1/seeker/courses/{courseId}/enroll` | `ROLE_JOB_SEEKER` | Quản lý hồ sơ & minh chứng, xem việc làm gợi ý kèm % phù hợp, ứng tuyển 1-click & theo dõi tiến độ/lịch phỏng vấn, xem & tải CV PDF tự động, nhận gợi ý và đăng ký khóa học nghề. |
| **Employer** | `GET / PUT /api/v1/employer/profile`<br/>`POST /api/v1/employer/business-license`<br/>`GET / POST /api/v1/employer/jobs`<br/>`PUT /api/v1/employer/jobs/{id}`<br/>`PATCH /api/v1/employer/jobs/{id}/close`<br/>`GET /api/v1/employer/jobs/{id}/applications` (lọc đạt tiêu chí tự động)<br/>`PATCH /api/v1/employer/applications/{id}/status`<br/>`POST /api/v1/employer/applications/{id}/interview`<br/>`GET /api/v1/employer/candidates/search`<br/>`GET /api/v1/employer/candidates/{seekerId}/cv/pdf` | `ROLE_EMPLOYER` | Nộp GPKD/MST, quản lý tin tuyển dụng & tiêu chí lọc tự động, xem/lọc ứng viên, cập nhật trạng thái đơn, đặt lịch phỏng vấn, tìm kiếm chủ động và tải CV ứng viên. |
| **Chat & Notify** | `GET /api/v1/messages/conversations`<br/>`GET /api/v1/messages/with/{partnerUserId}`<br/>`POST /api/v1/messages`<br/>`GET /api/v1/notifications`<br/>`PATCH /api/v1/notifications/{id}/read`<br/>`PATCH /api/v1/notifications/read-all` | Authenticated | Nhắn tin 1-1 giữa Người lao động & Doanh nghiệp; quản lý thông báo và số chưa đọc. |
| **Admin** | `GET /api/v1/admin/dashboard/stats`<br/>`GET /api/v1/admin/reports/export/excel`<br/>`GET /api/v1/admin/reports/export/pdf`<br/>`GET /api/v1/admin/jobs` & `PATCH /api/v1/admin/jobs/{id}/moderate`<br/>`GET /api/v1/admin/employers` & `PATCH /api/v1/admin/employers/{id}/verify`<br/>`GET /api/v1/admin/seekers` & `PATCH /api/v1/admin/seekers/{id}/verify`<br/>`GET /api/v1/admin/users` & `PATCH /api/v1/admin/users/{id}/status`<br/>`POST / PUT / DELETE /api/v1/admin/courses` | `ROLE_ADMIN` | Kiểm duyệt tin (kèm cảnh báo lừa đảo & lý do), xác thực doanh nghiệp, xác minh trạng thái thất nghiệp, khóa/mở tài khoản, thống kê biểu đồ, xuất Excel/PDF, quản lý khóa học nghề. |

---

## 6. Thiết kế Giao diện Web (Tối giản, Thân thiện Lao động phổ thông & Mobile-First)

### 6.1. Nguyên tắc UX đặc thù cho lao động phổ thông
- **Ngôn ngữ bình dị, rõ ràng**: Dùng nhãn trực quan (*"Việc gần nhà"*, *"Không cần kinh nghiệm"*, *"Ứng tuyển ngay 1 chạm"*, *"Tải CV mẫu đẹp"*), tránh thuật ngữ tiếng Anh khó hiểu.
- **Kích thước chạm lớn & tương phản cao**: Nút bấm tối thiểu `44px`, font chữ dễ đọc (`15px–16px`), bảng màu An sinh xã hội (Xanh dương tin cậy `#0F52BA`, Xanh lá thành công `#15803D`, Cam nhấn hành động `#EA580C`, nền sáng sạch `#F8FAFC`).
- **Tối ưu điện thoại**: Thanh điều hướng cố định dưới màn hình (*Bottom Navigation Bar*) trên di động cho phân hệ Người lao động để thao tác bằng một ngón cái; thẻ việc làm (Job Card) xếp dọc gọn gàng.
- **Minh bạch thuật toán**: Mỗi việc làm hiển thị vòng tròn/thanh **% Phù hợp** kèm 3 dòng phân tích ngắn: *Kỹ năng (x/y)* • *Cách nhà z km* • *Mức lương*.

### 6.2. Các màn hình chính
1. **`index.html` — Trang chủ & Tìm việc nhanh**: Thanh tìm kiếm đơn giản, nút lọc nhanh *"Không cần kinh nghiệm"* và *"Gần tôi (5km / 10km / 15km)"*, danh sách việc làm đã duyệt, đăng nhập nhanh với nút điền sẵn tài khoản demo (tiện thuyết trình/kiểm thử).
2. **`auth.html` — Đăng nhập & Đăng ký**: Chọn vai trò rõ ràng; tab Người lao động có bước kiểm tra CCCD 12 số + xác thực OTP VNeID mô phỏng; tab Doanh nghiệp có nhập MST & tải file GPKD.
3. **`seeker.html` — Cổng Người thất nghiệp**:
   - Tab 1: **Việc gợi ý (% Phù hợp)** + lọc bán kính gần nhà & không cần kinh nghiệm + nút **Ứng tuyển 1-click**.
   - Tab 2: **Đơn đã nộp** với thanh tiến trình trực quan (`Đã gửi` → `Đã xem` → `Mời phỏng vấn` → `Được nhận / Từ chối`) + thẻ lịch phỏng vấn nổi bật.
   - Tab 3: **Hồ sơ & CV PDF** (khai báo thông tin, chọn kỹ năng, tải minh chứng thất nghiệp, xác thực VNeID, xem trước CV & bấm **Tải CV PDF**).
   - Tab 4: **Khóa học nghề gợi ý** (liệt kê kỹ năng còn thiếu và danh sách khóa học tương ứng có huy hiệu *"Hỗ trợ BHTN"*, nút Đăng ký học).
   - Tab 5: **Tin nhắn** với Nhà tuyển dụng & **Chuông thông báo**.
4. **`employer.html` — Cổng Doanh nghiệp**:
   - Banner trạng thái xác thực GPKD/MST; quản lý hồ sơ công ty & tải lại GPKD nếu cần.
   - Quản lý tin tuyển dụng (Đăng / Sửa / Đóng tin, xem lý do từ chối nếu có, thiết lập khối **Tiêu chí lọc ứng viên tự động**).
   - Quản lý ứng viên theo từng tin (bộ lọc *"Chỉ hiện ứng viên Đạt tiêu chí tự động"*, xem % phù hợp, tải CV PDF, chuyển trạng thái đơn, mở Modal **Đặt lịch phỏng vấn**).
   - Tìm kiếm chủ động ứng viên đang tìm việc & Khung **Tin nhắn**.
5. **`admin.html` — Cổng Cán bộ quản lý**:
   - **Tổng quan & Thống kê (Chart.js)**: 5 thẻ KPI + 5 biểu đồ tương tác (Độ tuổi, Giới tính, Khu vực, Ngành nghề, Tỷ lệ kết nối thành công) + 2 nút lớn **Xuất Excel (.xlsx)** và **Xuất Báo cáo PDF (.pdf)**.
   - **Kiểm duyệt tin tuyển dụng**: Bảng tin chờ duyệt kèm huy hiệu cảnh báo lừa đảo (Anti-Scam), nút Duyệt / Từ chối (bắt buộc nhập lý do).
   - **Xác thực Doanh nghiệp**: Xem MST & ảnh/PDF GPKD ngay trong Modal, Duyệt / Từ chối.
   - **Xác minh Người thất nghiệp**: Xem CCCD/VNeID & ảnh/PDF minh chứng thất nghiệp, Xác minh / Từ chối.
   - **Quản lý Tài khoản** (Khóa/Mở kèm lý do) & **Quản lý Khóa học nghề**.

---

## 7. Lộ trình Triển khai theo 4 Giai đoạn

### Giai đoạn 1: Khởi tạo dự án & Cơ sở dữ liệu
- Thiết lập `pom.xml`, Maven Wrapper (`mvnw.cmd`), `application.yml`, `application-test.yml`.
- Viết hoàn chỉnh `database/schema.sql` (15 bảng, FK, Indexes, tương thích MySQL 8 & MariaDB) và `database/seed.sql` (dữ liệu mẫu tiếng Việt đầy đủ, mật khẩu BCrypt chuẩn).
- Xây dựng 15 JPA Entities, Enums và Spring Data JPA Repositories.

### Giai đoạn 2: Backend RESTful API + Security + Thuật toán cốt lõi
- Cài đặt Spring Security + JWT RBAC + `GlobalExceptionHandler` + `FileStorageService`.
- Cài đặt `VneidMockService` & `AntiScamService`.
- Cài đặt `JobMatchingService` (chấm điểm trọng số Kỹ năng + Haversine + Lương + tiêu chí lọc tự động) và `CourseRecommendationService`.
- Cài đặt `CvPdfService` (OpenPDF + font Unicode tiếng Việt) và `ReportExportService` (Apache POI Excel nhiều sheet + OpenPDF báo cáo thống kê).
- Hoàn thiện toàn bộ Service & REST Controller cho 3 phân hệ (`Auth`, `Public`, `Seeker`, `Employer`, `Admin`, `Message`, `Notification`, `File`).

### Giai đoạn 3: Frontend Web Application (Mobile-First)
- Xây dựng hệ thống CSS tối giản, tương phản cao, responsive điện thoại (`app.css`) và lớp tiện ích JS (`api.js`, `auth.js`, `locations.js`, `ui.js`).
- Xây dựng đầy đủ 5 giao diện (`index.html`, `auth.html`, `seeker.html`, `employer.html`, `admin.html`) kết nối hoàn chỉnh toàn bộ API, Chart.js, chat, thông báo, tải CV PDF và tải báo cáo Excel/PDF.
- Viết `README.md` hướng dẫn chạy dự án từng bước.

### Giai đoạn 4: Kiểm thử Tự động & Chạy thực tế End-to-End
- Viết và chạy bộ test JUnit 5 + MockMvc (kiểm thử thuật toán Job Matching, gợi ý khóa học, xuất PDF/Excel tiếng Việt, phân quyền RBAC và luồng ứng tuyển).
- Biên dịch dự án thực tế bằng Maven, kiểm tra nạp `schema.sql` & `seed.sql`, khởi chạy Spring Boot Server.
- Kiểm thử chạy thực tế trực tiếp các API & luồng thao tác của cả 3 vai trò (Job Seeker, Employer, Admin), xác minh file CV PDF và báo cáo Excel/PDF tạo ra hợp lệ.

---

> **Trạng thái hiện tại:** Đã hoàn tất Bước 1 (Thiết kế kiến trúc, CSDL & Kế hoạch triển khai). Đang chờ xác nhận của bạn để bắt đầu code tự động từ Giai đoạn 1 → Giai đoạn 4.
