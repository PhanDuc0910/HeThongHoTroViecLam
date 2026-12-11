-- ============================================================================
-- HỆ THỐNG HỖ TRỢ TÌM KIẾM VÀ QUẢN LÝ VIỆC LÀM CHO NGƯỜI THẤT NGHIỆP
-- File: database/seed.sql — Dữ liệu mẫu tiếng Việt đầy đủ để chạy demo ngay
--
-- TÀI KHOẢN DEMO:
--   1. Cán bộ quản lý (Admin):       admin@vieclamansinh.vn   / Admin@123
--   2. Người thất nghiệp (Đã duyệt): nguyenvanan@gmail.com    / 123456
--   3. Người thất nghiệp (Chờ duyệt): tranthibinh@gmail.com   / 123456
--   4. Doanh nghiệp (Đã xác thực):   hr@logivina.vn           / 123456
--   5. Doanh nghiệp (Chờ xác thực):  tuyendung@saigonfood.vn  / 123456
-- ============================================================================

USE unemployment_support_db;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE course_enrollments;
TRUNCATE TABLE course_skills;
TRUNCATE TABLE courses;
TRUNCATE TABLE notifications;
TRUNCATE TABLE messages;
TRUNCATE TABLE interviews;
TRUNCATE TABLE applications;
TRUNCATE TABLE job_skills;
TRUNCATE TABLE job_postings;
TRUNCATE TABLE seeker_skills;
TRUNCATE TABLE employer_profiles;
TRUNCATE TABLE job_seeker_profiles;
TRUNCATE TABLE skills;
TRUNCATE TABLE industries;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- 1. INDUSTRIES (10 ngành nghề phổ biến cho lao động phổ thông & kỹ thuật)
-- ----------------------------------------------------------------------------
INSERT INTO industries (id, code, name, description) VALUES
(1, 'SAN_XUAT', 'Sản xuất & Công nhân nhà máy', 'Lắp ráp linh kiện, vận hành dây chuyền, đóng gói sản phẩm công nghiệp'),
(2, 'KHO_VAN', 'Kho vận & Logistics', 'Nhân viên kho, kiểm đếm, xếp dỡ, lái xe nâng, điều phối giao nhận'),
(3, 'BAN_HANG', 'Bán hàng & Siêu thị', 'Nhân viên bán hàng, thu ngân, sắp xếp quầy kệ tại siêu thị và cửa hàng tiện lợi'),
(4, 'NHA_HANG_KS', 'Nhà hàng, Khách sạn & Ẩm thực', 'Phục vụ, phụ bếp, pha chế, buồng phòng, lễ tân'),
(5, 'CO_KHI_XD', 'Cơ khí, Điện & Xây dựng', 'Thợ hàn, vận hành CNC, điện dân dụng, điện công nghiệp, bảo trì'),
(6, 'MAY_MAC', 'May mặc & Da giày', 'Công nhân may công nghiệp, cắt vải, kiểm hàng QC may mặc'),
(7, 'LAI_XE', 'Lái xe & Giao hàng', 'Tài xế xe tải bằng B2/C, giao hàng xe máy nội thành'),
(8, 'BAO_VE_VS', 'Bảo vệ & Vệ sinh công nghiệp', 'Nhân viên bảo vệ ca trực, tạp vụ văn phòng, vệ sinh công nghiệp'),
(9, 'HANH_CHINH', 'Hành chính, Nhập liệu & Văn phòng', 'Nhân viên nhập liệu, trực tổng đài, hành chính kho, lễ tân'),
(10, 'CHAM_SOC', 'Chăm sóc khách hàng & Giúp việc', 'Chăm sóc khách hàng, giúp việc theo giờ, chăm sóc người cao tuổi');

-- ----------------------------------------------------------------------------
-- 2. SKILLS (20 kỹ năng nghề chuẩn hóa)
-- ----------------------------------------------------------------------------
INSERT INTO skills (id, name, category, description) VALUES
(1, 'Đóng gói & Phân loại hàng hóa', 'Phổ thông', 'Thành thạo đóng gói, dán tem, phân loại hàng theo mã đơn'),
(2, 'Kiểm kê kho cơ bản', 'Kho vận', 'Ghi chép xuất nhập tồn, kiểm đếm hàng hóa chính xác'),
(3, 'Lái xe nâng (Chứng chỉ)', 'Kho vận', 'Vận hành xe nâng điện/dầu an toàn trong kho bãi'),
(4, 'Quản lý kho bằng phần mềm', 'Kho vận', 'Sử dụng máy quét mã vạch và phần mềm WMS/Excel kho'),
(5, 'An toàn lao động & PCCC', 'Phổ thông', 'Nắm vững quy tắc an toàn lao động và phòng cháy chữa cháy'),
(6, 'Lắp ráp linh kiện điện tử', 'Kỹ thuật', 'Thao tác nhanh, tỉ mỉ trên dây chuyền lắp ráp điện tử'),
(7, 'Kiểm tra chất lượng (QC)', 'Kỹ thuật', 'Kiểm tra ngoại quan, phát hiện lỗi sản phẩm theo tiêu chuẩn'),
(8, 'Vận hành máy CNC cơ bản', 'Kỹ thuật', 'Đọc bản vẽ cơ bản và vận hành máy gia công CNC'),
(9, 'Hàn điện / Hàn MIG', 'Kỹ thuật', 'Thực hiện mối hàn kết cấu sắt thép dân dụng và công nghiệp'),
(10, 'Điện dân dụng & Bảo trì', 'Kỹ thuật', 'Lắp đặt, sửa chữa hệ thống điện nước cơ bản'),
(11, 'May công nghiệp (1 kim / vắt sổ)', 'May mặc', 'Sử dụng thành thạo máy may 1 kim, vắt sổ tốc độ cao'),
(12, 'Bán hàng & Thu ngân POS', 'Dịch vụ', 'Tư vấn khách hàng và thanh toán bằng máy POS'),
(13, 'Giao tiếp khách hàng', 'Dịch vụ', 'Thái độ niềm nở, xử lý tình huống với khách hàng'),
(14, 'Phụ bếp & Chế biến cơ bản', 'Dịch vụ', 'Sơ chế thực phẩm, đảm bảo vệ sinh an toàn thực phẩm'),
(15, 'Pha chế đồ uống cơ bản', 'Dịch vụ', 'Pha chế trà, cà phê, nước ép theo công thức chuẩn'),
(16, 'Lái xe bằng B2 / C', 'Vận tải', 'Có giấy phép lái xe hạng B2 hoặc C, thông thạo đường'),
(17, 'Giao hàng bằng xe máy', 'Vận tải', 'Thông thạo đường phố, sử dụng ứng dụng giao hàng thành thạo'),
(18, 'Tin học văn phòng cơ bản', 'Văn phòng', 'Sử dụng Word, Excel cơ bản để lập bảng biểu, báo cáo'),
(19, 'Nghiệp vụ bảo vệ & Giám sát', 'Phổ thông', 'Kiểm soát ra vào, tuần tra và xử lý sự cố an ninh'),
(20, 'Làm việc theo ca linh hoạt', 'Phổ thông', 'Sẵn sàng làm việc ca ngày/đêm hoặc tăng ca khi cần');

-- ----------------------------------------------------------------------------
-- 3. USERS (1 Admin + 6 Employers + 12 Job Seekers)
-- Mật khẩu:
--   Admin (id=1):        Admin@123
--   Các tài khoản khác:  123456
-- ----------------------------------------------------------------------------
INSERT INTO users (id, email, phone, password_hash, full_name, role, status, lock_reason, created_at) VALUES
-- Admin
(1, 'admin@vieclamansinh.vn', '0901000001', '$2a$10$HqY3drzisfDemUlN./Nfye0cxzvdPHUD4A00Ux3R8JwXMsYeuz0dW', 'Nguyễn Minh Quang (Cán bộ Sở LĐTBXH)', 'ADMIN', 'ACTIVE', NULL, '2026-08-01 08:00:00'),

-- Employers (id 2..7)
(2, 'hr@logivina.vn', '0902000002', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Nguyễn Quốc Hưng', 'EMPLOYER', 'ACTIVE', NULL, '2026-08-10 09:00:00'),
(3, 'tuyendung@bacninhtech.vn', '0902000003', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Phạm Thị Thu Hà', 'EMPLOYER', 'ACTIVE', NULL, '2026-08-15 10:30:00'),
(4, 'nhansu@winmartplus-demo.vn', '0902000004', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Lê Hoàng Nam', 'EMPLOYER', 'ACTIVE', NULL, '2026-09-01 08:45:00'),
(5, 'hr@binhduonggarment.vn', '0902000005', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Trần Minh Đức', 'EMPLOYER', 'ACTIVE', NULL, '2026-09-12 14:20:00'),
(6, 'tuyendung@saigonfood.vn', '0902000006', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Võ Thị Ngọc Ánh', 'EMPLOYER', 'ACTIVE', NULL, '2026-11-20 11:00:00'),
(7, 'contact@nhanhgiau-demo.vn', '0902000007', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Đặng Văn Lợi', 'EMPLOYER', 'ACTIVE', NULL, '2026-11-18 16:00:00'),

-- Job Seekers (id 8..19)
(8, 'nguyenvanan@gmail.com', '0981111001', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Nguyễn Văn An', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-09-16 09:00:00'),
(9, 'tranthibinh@gmail.com', '0981111002', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Trần Thị Bình', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-10-02 10:15:00'),
(10, 'levancuong@gmail.com', '0981111003', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Lê Văn Cường', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-09-20 08:30:00'),
(11, 'phamthidung@gmail.com', '0981111004', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Phạm Thị Dung', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-09-25 13:45:00'),
(12, 'hoangvanhai@gmail.com', '0981111005', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Hoàng Văn Hải', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-10-05 15:00:00'),
(13, 'vuthilan@gmail.com', '0981111006', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Vũ Thị Lan', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-10-11 09:20:00'),
(14, 'dangvanminh@gmail.com', '0981111007', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Đặng Văn Minh', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-10-18 11:10:00'),
(15, 'buithingoc@gmail.com', '0981111008', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Bùi Thị Ngọc', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-10-22 14:00:00'),
(16, 'dovanphong@gmail.com', '0981111009', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Đỗ Văn Phong', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-11-01 08:50:00'),
(17, 'ngothiquynh@gmail.com', '0981111010', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Ngô Thị Quỳnh', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-11-08 16:30:00'),
(18, 'lyvanson@gmail.com', '0981111011', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Lý Văn Sơn', 'JOB_SEEKER', 'ACTIVE', NULL, '2026-11-12 09:40:00'),
(19, 'truongthitam@gmail.com', '0981111012', '$2a$10$3mhF/CFUpSWBCruE8kkFv.XQsDEqgmeTlFvSxvfNlxPT4Wymum1eS', 'Trương Thị Tâm', 'JOB_SEEKER', 'LOCKED', 'Tài khoản gửi spam nhiều đơn không đúng thông tin cá nhân', '2026-11-14 10:00:00');

-- ----------------------------------------------------------------------------
-- 4. EMPLOYER PROFILES (6 doanh nghiệp)
-- ----------------------------------------------------------------------------
INSERT INTO employer_profiles (id, user_id, company_name, tax_code, business_license_url, industry_id, company_size, contact_person, contact_phone, website, province, district, address_detail, latitude, longitude, description, verification_status, verification_note, verified_by, verified_at) VALUES
(1, 2, 'Công ty TNHH Logistics & Kho Vận Việt Nam (LogiVina)', '0108234567', '/api/v1/files/sample-gpkd.svg', 2, '200 - 500 nhân sự', 'Nguyễn Quốc Hưng', '0902000002', 'https://logivina.vn', 'Hà Nội', 'Đông Anh', 'KCN Quang Minh - Bắc Thăng Long, Đông Anh, Hà Nội', 21.1435000, 105.7862000, 'Doanh nghiệp cung cấp dịch vụ kho bãi thông minh, phân loại hàng hóa và vận tải khu vực phía Bắc. Đóng đầy đủ BHXH, có xe đưa đón công nhân.', 'VERIFIED', 'Giấy phép kinh doanh hợp lệ, đã đối chiếu MST', 1, '2026-08-12 10:00:00'),
(2, 3, 'Công ty TNHH Điện tử Công nghệ Bắc Ninh', '2300987654', '/api/v1/files/sample-gpkd.svg', 1, '500 - 1000 nhân sự', 'Phạm Thị Thu Hà', '0902000003', 'https://bacninhtech.vn', 'Bắc Ninh', 'Yên Phong', 'KCN Yên Phong, Huyện Yên Phong, Tỉnh Bắc Ninh', 21.1964000, 105.9830000, 'Nhà máy lắp ráp linh kiện điện tử xuất khẩu. Hỗ trợ ký túc xá miễn phí và đào tạo tay nghề từ đầu cho lao động phổ thông.', 'VERIFIED', 'Đã xác thực GPKD và địa chỉ nhà máy', 1, '2026-08-16 14:00:00'),
(3, 4, 'Hệ thống Siêu thị Tiện ích An Tâm Mart', '0109456123', '/api/v1/files/sample-gpkd.svg', 3, '100 - 200 nhân sự', 'Lê Hoàng Nam', '0902000004', 'https://antammart.vn', 'Hà Nội', 'Cầu Giấy', 'Số 120 Xuân Thủy, Quận Cầu Giấy, Hà Nội', 21.0368000, 105.7832000, 'Chuỗi siêu thị thực phẩm sạch và hàng tiêu dùng thiết yếu với 25 cửa hàng tại Hà Nội, môi trường làm việc thân thiện, lương đúng hạn.', 'VERIFIED', 'Hồ sơ doanh nghiệp đầy đủ, hợp lệ', 1, '2026-09-02 09:30:00'),
(4, 5, 'Công ty Cổ phần May Xuất Khẩu Bình Dương', '3701567890', '/api/v1/files/sample-gpkd.svg', 6, '500 - 1000 nhân sự', 'Trần Minh Đức', '0902000005', 'https://bdgarment.vn', 'Bình Dương', 'Thuận An', 'KCN VSIP 1, TP. Thuận An, Bình Dương', 10.9167000, 106.7185000, 'Chuyên sản xuất hàng may mặc xuất khẩu đi châu Âu và Nhật Bản. Hỗ trợ tiền nhà trọ, phụ cấp con nhỏ và đào tạo may miễn phí.', 'VERIFIED', 'Xác thực thành công qua cổng ĐKKD', 1, '2026-09-14 15:00:00'),
(5, 6, 'Công ty TNHH Chế biến Thực phẩm Sài Gòn Xanh', '0316789123', '/api/v1/files/sample-gpkd.svg', 4, '50 - 100 nhân sự', 'Võ Thị Ngọc Ánh', '0902000006', 'https://saigonfood.vn', 'TP. Hồ Chí Minh', 'Quận Tân Bình', 'Số 45 Cộng Hòa, Quận Tân Bình, TP. Hồ Chí Minh', 10.8015000, 106.6472000, 'Chuỗi bếp trung tâm và cửa hàng suất ăn công nghiệp, thực phẩm sơ chế sạch tại TP.HCM.', 'PENDING', NULL, NULL, NULL),
(6, 7, 'Cơ sở Kinh doanh Dịch vụ Nhanh Giàu 247', '0399999888', '/api/v1/files/sample-gpkd.svg', 9, '10 - 50 nhân sự', 'Đặng Văn Lợi', '0902000007', NULL, 'TP. Hồ Chí Minh', 'Quận 12', 'Đường Tô Ký, Quận 12, TP. Hồ Chí Minh', 10.8588000, 106.6256000, 'Tuyển cộng tác viên chốt đơn tại nhà.', 'REJECTED', 'Mã số thuế không khớp tên đơn vị trên giấy phép kinh doanh tải lên', 1, '2026-11-19 10:00:00');

-- ----------------------------------------------------------------------------
-- 5. JOB SEEKER PROFILES (12 hồ sơ người thất nghiệp đa dạng độ tuổi/giới tính/tỉnh thành)
-- ----------------------------------------------------------------------------
INSERT INTO job_seeker_profiles (id, user_id, cccd_number, vneid_verified, vneid_verified_at, date_of_birth, gender, province, district, ward, address_detail, latitude, longitude, education_level, experience_months, desired_industry_id, desired_job_title, expected_salary_min, desired_radius_km, bio, work_history_json, unemployment_start_date, unemployment_reason, receiving_bhtn, unemployment_proof_url, verification_status, verification_note, verified_by, verified_at, is_seeking_job) VALUES
(1, 8, '001095012345', 1, '2026-09-16 09:10:00', '1995-04-12', 'MALE', 'Hà Nội', 'Cầu Giấy', 'Phường Dịch Vọng', 'Ngõ 68 Cầu Giấy, Quận Cầu Giấy, Hà Nội', 21.0338000, 105.7941000, 'HIGH_SCHOOL', 36, 2, 'Nhân viên kho vận / Đóng gói hàng hóa', 8500000, 18.0,
 'Chăm chỉ, sức khỏe tốt, có 3 năm kinh nghiệm kiểm đếm và đóng gói hàng hóa trong kho phân phối. Mong muốn tìm việc ổn định gần khu vực Cầu Giấy hoặc Đông Anh.',
 '[{"company":"Công ty CP Giao nhận Đông Đô","role":"Nhân viên kiểm kho & đóng gói","period":"03/2023 - 09/2026","description":"Kiểm đếm hàng xuất nhập, phân loại đơn hàng theo tuyến, hỗ trợ bốc xếp."},{"company":"Siêu thị điện máy Minh Long","role":"Nhân viên kho hàng","period":"06/2021 - 02/2023","description":"Sắp xếp hàng trong kho, hỗ trợ giao nhận nội bộ."}]',
 '2026-09-15', 'Công ty cũ giải thể chi nhánh Hà Nội', 1, '/api/v1/files/sample-minhchung-bhtn.svg', 'VERIFIED', 'Đã đối chiếu quyết định hưởng BHTN hợp lệ', 1, '2026-09-18 10:00:00', 1),

(2, 9, '079199045678', 1, '2026-10-02 10:25:00', '1999-08-22', 'FEMALE', 'TP. Hồ Chí Minh', 'Quận Tân Bình', 'Phường 12', 'Đường Trường Chinh, Quận Tân Bình, TP.HCM', 10.7990000, 106.6420000, 'HIGH_SCHOOL', 12, 3, 'Nhân viên bán hàng / Phụ bếp', 7500000, 12.0,
 'Nhanh nhẹn, thật thà, giao tiếp tốt, có thể làm xoay ca sáng/chiều.',
 '[{"company":"Cửa hàng tiện lợi MiniShop","role":"Nhân viên bán hàng & thu ngân","period":"09/2025 - 09/2026","description":"Bán hàng, tính tiền POS, kiểm date và trưng bày sản phẩm."}]',
 '2026-09-30', 'Cửa hàng thu hẹp mặt bằng kinh doanh', 1, '/api/v1/files/sample-minhchung-bhtn.svg', 'PENDING', NULL, NULL, NULL, 1),

(3, 10, '027088023456', 1, '2026-09-20 08:40:00', '1988-11-05', 'MALE', 'Bắc Ninh', 'Yên Phong', 'Xã Long Châu', 'Thôn Mẫn Xá, Huyện Yên Phong, Bắc Ninh', 21.2015000, 105.9750000, 'VOCATIONAL', 60, 5, 'Thợ cơ khí / Công nhân vận hành máy', 10000000, 20.0,
 'Có bằng trung cấp nghề cơ khí, kinh nghiệm vận hành CNC và hàn điện 5 năm, chịu khó tăng ca.',
 '[{"company":"Công ty Cơ khí Hưng Thịnh","role":"Thợ hàn & vận hành CNC","period":"05/2021 - 09/2026","description":"Gia công chi tiết cơ khí theo bản vẽ, bảo dưỡng máy định kỳ."}]',
 '2026-09-10', 'Doanh nghiệp giảm đơn hàng xuất khẩu', 1, '/api/v1/files/sample-minhchung-bhtn.svg', 'VERIFIED', 'Đã xác minh sổ BHXH và quyết định nghỉ việc', 1, '2026-09-22 09:00:00', 1),

(4, 11, '074192034567', 1, '2026-09-25 14:00:00', '1992-03-18', 'FEMALE', 'Bình Dương', 'Thuận An', 'Phường Bình Hòa', 'Khu phố Đồng An, TP. Thuận An, Bình Dương', 10.9120000, 106.7240000, 'SECONDARY', 48, 6, 'Công nhân may công nghiệp', 8000000, 10.0,
 'Thành thạo máy may 1 kim và vắt sổ, từng làm chuyền trưởng tổ may áo sơ mi.',
 '[{"company":"Xí nghiệp May Hồng Hà","role":"Công nhân may công nghiệp","period":"02/2022 - 09/2026","description":"May công đoạn ráp thân áo, kiểm lỗi đường may."}]',
 '2026-09-20', 'Nhà máy chuyển địa điểm sang tỉnh khác', 1, '/api/v1/files/sample-minhchung-bhtn.svg', 'VERIFIED', 'Xác minh hợp lệ', 1, '2026-09-27 11:00:00', 1),

(5, 12, '001076056789', 1, '2026-10-05 15:10:00', '1976-07-09', 'MALE', 'Hà Nội', 'Đông Anh', 'Thị trấn Đông Anh', 'Tổ 4, Thị trấn Đông Anh, Hà Nội', 21.1390000, 105.8470000, 'HIGH_SCHOOL', 84, 8, 'Nhân viên bảo vệ / Lái xe', 7500000, 15.0,
 'Bộ đội xuất ngũ, kỷ luật cao, không ngại ca đêm, có bằng lái xe B2.',
 '[{"company":"Công ty Dịch vụ Bảo vệ Đại An","role":"Nhân viên bảo vệ mục tiêu nhà máy","period":"01/2019 - 10/2026","description":"Kiểm soát phương tiện ra vào kho, tuần tra an ninh PCCC."}]',
 '2026-10-01', 'Hết hợp đồng dự án bảo vệ', 0, '/api/v1/files/sample-minhchung-bhtn.svg', 'VERIFIED', 'Đã xác minh tình trạng thất nghiệp', 1, '2026-10-07 14:30:00', 1),

(6, 13, '031102067890', 1, '2026-10-11 09:30:00', '2002-01-25', 'FEMALE', 'Hà Nội', 'Nam Từ Liêm', 'Phường Mỹ Đình 2', 'Đường Nguyễn Hoàng, Nam Từ Liêm, Hà Nội', 21.0295000, 105.7745000, 'COLLEGE', 6, 3, 'Nhân viên thu ngân / Hành chính kho', 7000000, 12.0,
 'Tốt nghiệp Cao đẳng Kế toán, biết Excel cơ bản và giao tiếp tốt, sẵn sàng đi làm ngay.',
 '[{"company":"Cửa hàng thời trang Mộc","role":"Thu ngân bán thời gian","period":"01/2026 - 09/2026","description":"Bán hàng, thu ngân, đối chiếu doanh thu cuối ngày."}]',
 '2026-10-01', 'Mới hết hợp đồng thử việc', 0, '/api/v1/files/sample-minhchung-bhtn.svg', 'VERIFIED', 'Hồ sơ đầy đủ', 1, '2026-10-12 16:00:00', 1),

(7, 14, '048082078901', 1, '2026-10-18 11:20:00', '1982-12-03', 'MALE', 'Đà Nẵng', 'Liên Chiểu', 'Phường Hòa Khánh Bắc', 'Đường Âu Cơ, Quận Liên Chiểu, Đà Nẵng', 16.0748000, 108.1510000, 'VOCATIONAL', 72, 7, 'Tài xế xe tải bằng C / Kho vận', 10500000, 25.0,
 'Kinh nghiệm 6 năm lái xe tải giao hàng khu vực miền Trung, cẩn thận, đúng giờ.',
 '[{"company":"Vận tải Miền Trung","role":"Tài xế xe tải 3.5 tấn","period":"06/2020 - 10/2026","description":"Giao hàng đại lý, bảo quản chứng từ giao nhận."}]',
 '2026-10-15', 'Công ty cắt giảm đầu xe', 1, '/api/v1/files/sample-minhchung-bhtn.svg', 'VERIFIED', 'Đã xác minh BHTN', 1, '2026-10-20 09:15:00', 1),

(8, 15, '031197089012', 1, '2026-10-22 14:15:00', '1997-06-14', 'FEMALE', 'Hải Phòng', 'An Dương', 'Xã Hồng Phong', 'Khu vực KCN Tràng Duệ, An Dương, Hải Phòng', 20.8480000, 106.5920000, 'HIGH_SCHOOL', 24, 1, 'Công nhân lắp ráp điện tử / QC', 8500000, 15.0,
 'Mắt tốt, thao tác nhanh, từng làm kiểm hàng QC linh kiện 2 năm.',
 '[{"company":"Công ty Điện tử Hải Phòng","role":"Công nhân QC","period":"10/2024 - 10/2026","description":"Kiểm tra ngoại quan bảng mạch trước khi đóng gói."}]',
 '2026-10-18', 'Hết hợp đồng thời vụ dài hạn', 1, '/api/v1/files/sample-minhchung-bhtn.svg', 'VERIFIED', 'Hợp lệ', 1, '2026-10-24 10:00:00', 1),

(9, 16, '001204090123', 1, '2026-11-01 09:00:00', '2004-05-19', 'MALE', 'Hà Nội', 'Hoàng Mai', 'Phường Giáp Bát', 'Đường Giải Phóng, Hoàng Mai, Hà Nội', 20.9805000, 105.8412000, 'HIGH_SCHOOL', 0, 7, 'Nhân viên giao hàng / Phụ kho không cần kinh nghiệm', 7000000, 15.0,
 'Thanh niên khỏe mạnh, thông thạo đường Hà Nội, có xe máy riêng, muốn tìm việc không yêu cầu kinh nghiệm.',
 '[]',
 '2026-10-25', 'Vừa hoàn thành nghĩa vụ quân sự, chưa có việc làm', 0, '/api/v1/files/sample-minhchung-bhtn.svg', 'PENDING', NULL, NULL, NULL, 1),

(10, 17, '074185011223', 1, '2026-11-08 16:40:00', '1985-09-30', 'FEMALE', 'Bình Dương', 'Dĩ An', 'Phường An Bình', 'Đường Lê Trọng Tấn, TP. Dĩ An, Bình Dương', 10.8825000, 106.7520000, 'SECONDARY', 36, 1, 'Công nhân đóng gói / Tạp vụ', 7200000, 12.0,
 'Chịu khó, sạch sẽ, trung thực, mong muốn làm giờ hành chính ổn định.',
 '[{"company":"Xưởng Bao bì Nam Việt","role":"Công nhân đóng gói","period":"08/2023 - 10/2026","description":"Đóng thùng carton, dán nhãn sản phẩm."}]',
 '2026-11-01', 'Xưởng tạm ngưng hoạt động', 1, '/api/v1/files/sample-minhchung-bhtn.svg', 'VERIFIED', 'Đã xác minh', 1, '2026-11-10 08:30:00', 1),

(11, 18, '027069022334', 0, NULL, '1969-02-11', 'MALE', 'Bắc Ninh', 'TP. Bắc Ninh', 'Phường Võ Cường', 'Đường Lý Thái Tổ, TP. Bắc Ninh', 21.1780000, 106.0680000, 'SECONDARY', 96, 8, 'Nhân viên bảo vệ ca ngày', 6500000, 15.0,
 'Sức khỏe ổn định, thật thà, có nhiều năm kinh nghiệm trông coi kho xưởng.',
 '[{"company":"Xưởng Gỗ Kinh Bắc","role":"Bảo vệ kho xưởng","period":"03/2018 - 11/2026","description":"Trông coi tài sản, ghi sổ xe ra vào."}]',
 '2026-11-05', 'Chủ xưởng nghỉ kinh doanh', 0, '/api/v1/files/sample-minhchung-bhtn.svg', 'REJECTED', 'Ảnh giấy xác nhận thất nghiệp bị mờ, vui lòng chụp rõ nét và tải lại', 1, '2026-11-15 11:00:00', 1),

(12, 19, '079194033445', 0, NULL, '1994-10-08', 'FEMALE', 'TP. Hồ Chí Minh', 'Quận Gò Vấp', 'Phường 7', 'Đường Phan Văn Trị, Gò Vấp, TP.HCM', 10.8270000, 106.6880000, 'HIGH_SCHOOL', 12, 4, 'Nhân viên phục vụ', 7000000, 10.0,
 'Từng làm phục vụ quán ăn.', '[]', '2026-11-10', 'Nghỉ việc cá nhân', 0, NULL, 'UNSUBMITTED', NULL, NULL, NULL, 0);

-- ----------------------------------------------------------------------------
-- 6. SEEKER SKILLS
-- ----------------------------------------------------------------------------
INSERT INTO seeker_skills (seeker_profile_id, skill_id, proficiency_level) VALUES
-- Nguyễn Văn An (id=1): Đóng gói, Kiểm kê kho, Làm việc theo ca (còn thiếu Lái xe nâng, Quản lý kho phần mềm, An toàn lao động -> sẽ gợi ý khóa học!)
(1, 1, 'ADVANCED'), (1, 2, 'INTERMEDIATE'), (1, 20, 'ADVANCED'),
-- Trần Thị Bình (id=2): Bán hàng POS, Giao tiếp, Phụ bếp
(2, 12, 'INTERMEDIATE'), (2, 13, 'ADVANCED'), (2, 14, 'BASIC'),
-- Lê Văn Cường (id=3): CNC, Hàn điện, Điện dân dụng, An toàn lao động
(3, 8, 'INTERMEDIATE'), (3, 9, 'ADVANCED'), (3, 10, 'INTERMEDIATE'), (3, 5, 'ADVANCED'),
-- Phạm Thị Dung (id=4): May công nghiệp, QC, Làm việc theo ca
(4, 11, 'ADVANCED'), (4, 7, 'INTERMEDIATE'), (4, 20, 'ADVANCED'),
-- Hoàng Văn Hải (id=5): Bảo vệ, Lái xe B2, An toàn lao động, Làm việc theo ca
(5, 19, 'ADVANCED'), (5, 16, 'INTERMEDIATE'), (5, 5, 'ADVANCED'), (5, 20, 'ADVANCED'),
-- Vũ Thị Lan (id=6): Bán hàng POS, Giao tiếp, Tin học văn phòng
(6, 12, 'INTERMEDIATE'), (6, 13, 'INTERMEDIATE'), (6, 18, 'INTERMEDIATE'),
-- Đặng Văn Minh (id=7): Lái xe B2/C, Kiểm kê kho, An toàn lao động
(7, 16, 'ADVANCED'), (7, 2, 'INTERMEDIATE'), (7, 5, 'INTERMEDIATE'),
-- Bùi Thị Ngọc (id=8): Lắp ráp điện tử, QC, Làm việc theo ca
(8, 6, 'ADVANCED'), (8, 7, 'ADVANCED'), (8, 20, 'ADVANCED'),
-- Đỗ Văn Phong (id=9): Giao hàng xe máy, Đóng gói, Làm việc theo ca
(9, 17, 'INTERMEDIATE'), (9, 1, 'BASIC'), (9, 20, 'ADVANCED'),
-- Ngô Thị Quỳnh (id=10): Đóng gói, Làm việc theo ca
(10, 1, 'ADVANCED'), (10, 20, 'INTERMEDIATE'),
-- Lý Văn Sơn (id=11): Bảo vệ
(11, 19, 'ADVANCED');

-- ----------------------------------------------------------------------------
-- 7. JOB POSTINGS (14 tin: 10 APPROVED, 3 PENDING_APPROVAL gồm 1 nghi vấn lừa đảo, 1 REJECTED)
-- ----------------------------------------------------------------------------
INSERT INTO job_postings (id, employer_id, industry_id, title, description, requirements, benefits, employment_type, salary_min, salary_max, salary_negotiable, positions_count, province, district, work_address, latitude, longitude, no_experience_required, min_experience_months, min_education_level, auto_filter_max_distance_km, auto_filter_min_match_score, require_verified_unemployment, deadline, status, moderation_note, scam_warning_flags, moderated_by, moderated_at, views_count, created_at) VALUES
(1, 1, 2, 'Nhân viên Kho vận & Đóng gói hàng hóa (KCN Quang Minh)',
 'Tiếp nhận, kiểm đếm, phân loại và đóng gói đơn hàng thương mại điện tử trong kho mát hiện đại. Môi trường an toàn, có hướng dẫn chi tiết ngày đầu.',
 'Sức khỏe tốt, trung thực, biết đọc viết rõ ràng. Ưu tiên ứng viên có kinh nghiệm kho hoặc sẵn sàng làm theo ca.',
 'Lương cứng + phụ cấp ăn trưa 35.000đ/ngày, đóng BHXH từ tháng đầu, xe đưa đón miễn phí từ Cầu Giấy & Đông Anh.',
 'FULL_TIME', 8500000, 11500000, 0, 15, 'Hà Nội', 'Đông Anh', 'KCN Quang Minh, Đông Anh, Hà Nội', 21.1435000, 105.7862000, 1, 0, 'SECONDARY', 25.0, 50, 0, '2027-02-28', 'APPROVED', 'Tin tuyển dụng minh bạch, đầy đủ chế độ BHXH', NULL, 1, '2026-10-05 09:00:00', 148, '2026-10-04 14:00:00'),

(2, 1, 2, 'Nhân viên Lái xe nâng & Quản lý tồn kho',
 'Vận hành xe nâng điện sắp xếp pallet hàng hóa trên kệ cao, quét mã vạch nhập xuất kho theo phiếu.',
 'Có chứng chỉ lái xe nâng, biết sử dụng máy quét/phần mềm kho cơ bản và tuân thủ an toàn lao động.',
 'Thu nhập 11 - 14 triệu/tháng, thưởng chuyên cần 800.000đ, khám sức khỏe định kỳ, thưởng tháng 13.',
 'FULL_TIME', 11000000, 14000000, 0, 5, 'Hà Nội', 'Đông Anh', 'KCN Quang Minh, Đông Anh, Hà Nội', 21.1435000, 105.7862000, 0, 6, 'HIGH_SCHOOL', 30.0, 45, 0, '2027-02-20', 'APPROVED', 'Đã duyệt', NULL, 1, '2026-10-12 10:00:00', 96, '2026-10-11 16:00:00'),

(3, 3, 3, 'Nhân viên Bán hàng & Thu ngân Siêu thị (Quận Cầu Giấy)',
 'Tư vấn khách mua thực phẩm, thanh toán tại quầy POS, trưng bày hàng hóa gọn gàng sạch sẽ.',
 'Không yêu cầu kinh nghiệm (được đào tạo 3 ngày có lương). Nhanh nhẹn, trung thực, giao tiếp lịch sự.',
 'Lương 7.5 - 9.5 triệu/tháng, làm xoay ca 8 tiếng/ngày, nghỉ 4 ngày/tháng, mua hàng giảm giá nội bộ.',
 'SHIFT', 7500000, 9500000, 0, 10, 'Hà Nội', 'Cầu Giấy', 'Số 120 Xuân Thủy, Quận Cầu Giấy, Hà Nội', 21.0368000, 105.7832000, 1, 0, 'HIGH_SCHOOL', 15.0, 50, 0, '2027-03-15', 'APPROVED', 'Đã duyệt', NULL, 1, '2026-10-15 08:30:00', 215, '2026-10-14 10:00:00'),

(4, 3, 2, 'Nhân viên Kiểm kê & Nhập liệu Kho Siêu thị (Cầu Giấy)',
 'Kiểm tra số lượng hàng nhập từ nhà cung cấp mỗi sáng, nhập số liệu tồn kho lên bảng Excel.',
 'Biết tin học văn phòng cơ bản và kiểm kê hàng hóa cẩn thận.',
 'Giờ hành chính 7h30 - 16h30, lương 8 - 10 triệu/tháng, BHXH đầy đủ, ưu tiên lao động đang hưởng BHTN.',
 'FULL_TIME', 8000000, 10000000, 0, 4, 'Hà Nội', 'Cầu Giấy', 'Số 120 Xuân Thủy, Quận Cầu Giấy, Hà Nội', 21.0368000, 105.7832000, 1, 0, 'HIGH_SCHOOL', 20.0, 50, 1, '2027-02-28', 'APPROVED', 'Tin ưu tiên người thất nghiệp, đã duyệt', NULL, 1, '2026-10-20 09:00:00', 132, '2026-10-19 15:00:00'),

(5, 2, 1, 'Công nhân Lắp ráp Linh kiện Điện tử (Không cần kinh nghiệm)',
 'Ngồi làm việc trong phòng sạch có điều hòa, lắp ráp và kiểm tra các chi tiết linh kiện điện tử nhỏ.',
 'Nam/Nữ 18 - 40 tuổi, không yêu cầu kinh nghiệm, công ty đào tạo bài bản từ đầu.',
 'Thu nhập 9 - 12.5 triệu/tháng (đã gồm phụ cấp), miễn phí ký túc xá và 2 bữa ăn ca, hỗ trợ tìm việc cho người mất việc.',
 'SHIFT', 9000000, 12500000, 0, 50, 'Bắc Ninh', 'Yên Phong', 'KCN Yên Phong, Huyện Yên Phong, Bắc Ninh', 21.1964000, 105.9830000, 1, 0, 'SECONDARY', 35.0, 40, 0, '2027-03-31', 'APPROVED', 'Đã duyệt', NULL, 1, '2026-10-08 11:00:00', 310, '2026-10-07 13:00:00'),

(6, 2, 5, 'Thợ Vận hành Máy CNC & Bảo trì Cơ khí',
 'Vận hành máy tiện/phay CNC gia công khung vỏ kim loại, bảo trì thiết bị nhà xưởng định kỳ.',
 'Có kinh nghiệm cơ khí từ 12 tháng, nắm vững an toàn lao động.',
 'Lương 11 - 15 triệu/tháng, phụ cấp độc hại, bảo hiểm tai nạn 24/7, thưởng lễ Tết.',
 'FULL_TIME', 11000000, 15000000, 0, 8, 'Bắc Ninh', 'Yên Phong', 'KCN Yên Phong, Huyện Yên Phong, Bắc Ninh', 21.1964000, 105.9830000, 0, 12, 'VOCATIONAL', 30.0, 55, 0, '2027-02-15', 'APPROVED', 'Đã duyệt', NULL, 1, '2026-10-18 10:30:00', 84, '2026-10-17 09:00:00'),

(7, 4, 6, 'Công nhân May Công nghiệp (Thu nhập theo sản phẩm + Lương cứng)',
 'May các công đoạn quần áo xuất khẩu trên dây chuyền hiện đại, xưởng rộng thoáng mát.',
 'Biết may máy 1 kim hoặc vắt sổ. Nhận cả thợ mới ra nghề chưa có nhiều kinh nghiệm.',
 'Lương đảm bảo 8.5 - 12 triệu/tháng, phụ cấp nhà trọ 600.000đ, phụ cấp nuôi con nhỏ 300.000đ/bé.',
 'FULL_TIME', 8500000, 12000000, 0, 30, 'Bình Dương', 'Thuận An', 'KCN VSIP 1, TP. Thuận An, Bình Dương', 10.9167000, 106.7185000, 1, 0, 'NONE', 20.0, 45, 0, '2027-03-20', 'APPROVED', 'Đã duyệt', NULL, 1, '2026-10-22 14:00:00', 190, '2026-10-21 16:00:00'),

(8, 4, 1, 'Công nhân Kiểm hàng QC & Đóng gói Thành phẩm (Không yêu cầu kinh nghiệm)',
 'Kiểm tra đường may, cắt chỉ thừa, là ủi và đóng gói sản phẩm vào thùng xuất khẩu.',
 'Không yêu cầu kinh nghiệm, mắt tốt, cẩn thận, chịu khó.',
 'Lương 7.5 - 9.5 triệu/tháng, làm giờ hành chính 8 tiếng, bao cơm trưa, đóng BHXH đầy đủ.',
 'FULL_TIME', 7500000, 9500000, 0, 20, 'Bình Dương', 'Thuận An', 'KCN VSIP 1, TP. Thuận An, Bình Dương', 10.9167000, 106.7185000, 1, 0, 'NONE', 20.0, 40, 0, '2027-03-10', 'APPROVED', 'Đã duyệt', NULL, 1, '2026-10-25 11:00:00', 124, '2026-10-24 14:00:00'),

(9, 1, 8, 'Nhân viên Bảo vệ Kho bãi & Kiểm soát cổng (Đi làm ngay)',
 'Trực cổng kiểm soát xe tải ra vào kho, ghi sổ nhật ký trực, tuần tra an toàn PCCC.',
 'Nam tuổi từ 25 - 55, lý lịch rõ ràng, sức khỏe tốt, không cần kinh nghiệm sẽ được hướng dẫn.',
 'Lương 7.5 - 9 triệu/tháng, cấp phát đồng phục miễn phí, hỗ trợ chỗ nghỉ ca, thưởng lễ Tết.',
 'SHIFT', 7500000, 9000000, 0, 6, 'Hà Nội', 'Đông Anh', 'KCN Quang Minh, Đông Anh, Hà Nội', 21.1435000, 105.7862000, 1, 0, 'SECONDARY', 25.0, 45, 0, '2027-02-28', 'APPROVED', 'Đã duyệt', NULL, 1, '2026-11-01 09:00:00', 112, '2026-10-31 15:00:00'),

(10, 1, 7, 'Nhân viên Giao hàng Xe máy Khu vực Cầu Giấy - Mỹ Đình',
 'Nhận hàng tại kho trung chuyển Cầu Giấy và giao tới tay khách hàng trong bán kính 5km.',
 'Có xe máy và điện thoại thông minh, không yêu cầu kinh nghiệm, thông thạo đường phố là lợi thế.',
 'Thu nhập 9 - 13 triệu/tháng theo sản lượng đơn + hỗ trợ xăng xe, đóng bảo hiểm tai nạn.',
 'FULL_TIME', 9000000, 13000000, 0, 12, 'Hà Nội', 'Cầu Giấy', 'Kho trung chuyển Dịch Vọng, Cầu Giấy, Hà Nội', 21.0320000, 105.7910000, 1, 0, 'NONE', 15.0, 40, 0, '2027-03-01', 'APPROVED', 'Đã duyệt', NULL, 1, '2026-11-05 10:00:00', 165, '2026-11-04 11:00:00'),

-- 3 Tin chờ duyệt (PENDING_APPROVAL) để demo phân hệ Admin kiểm duyệt (bao gồm 1 tin cảnh báo Anti-Scam)
(11, 3, 3, 'Nhân viên Sắp xếp Kho & Giao hàng Thời vụ Tết (Quận Cầu Giấy)',
 'Hỗ trợ sắp xếp hàng hóa siêu thị và đóng gói giỏ quà Tết theo ca linh hoạt 4-8 tiếng.',
 'Không yêu cầu kinh nghiệm, nhận sinh viên và lao động đang tìm việc tạm thời.',
 'Lương 280.000đ/ngày, trả lương theo tuần, bao ăn ca.',
 'SEASONAL', 7000000, 8500000, 0, 20, 'Hà Nội', 'Cầu Giấy', 'Số 120 Xuân Thủy, Cầu Giấy, Hà Nội', 21.0368000, 105.7832000, 1, 0, 'NONE', 15.0, 40, 0, '2027-01-30', 'PENDING_APPROVAL', NULL, NULL, NULL, NULL, 12, '2026-12-08 09:30:00'),

(12, 2, 5, 'Thợ Điện Công nghiệp & Bảo trì Dây chuyền Nhà máy',
 'Kiểm tra hệ thống tủ điện, sửa chữa sự cố điện dân dụng và máy móc trong xưởng sản xuất.',
 'Có bằng nghề điện hoặc kinh nghiệm sửa chữa điện từ 12 tháng trở lên.',
 'Lương 12 - 16 triệu/tháng, thưởng quý, xe đưa đón từ Hà Nội và Bắc Ninh.',
 'FULL_TIME', 12000000, 16000000, 0, 4, 'Bắc Ninh', 'Yên Phong', 'KCN Yên Phong, Bắc Ninh', 21.1964000, 105.9830000, 0, 12, 'VOCATIONAL', 35.0, 50, 0, '2027-02-28', 'PENDING_APPROVAL', NULL, NULL, NULL, NULL, 5, '2026-12-09 14:20:00'),

(13, 1, 9, 'Việc nhẹ lương cao tại nhà - Chốt đơn hưởng hoa hồng 45 triệu/tháng',
 'Chỉ cần ngồi tại nhà nhắn tin xác nhận đơn hàng, không cần đến công ty, việc nhẹ lương cao. Ứng viên chuyển khoản trước 500.000đ đặt cọc phí giữ chỗ để nhận tài khoản làm việc.',
 'Không yêu cầu kinh nghiệm, ai cũng làm được.',
 'Thu nhập 35 - 45 triệu/tháng ngay tuần đầu.',
 'PART_TIME', 35000000, 45000000, 0, 100, 'Hà Nội', 'Cầu Giấy', 'Làm online tại nhà', 21.0368000, 105.7832000, 1, 0, 'NONE', NULL, NULL, 0, '2027-01-15', 'PENDING_APPROVAL', NULL, 'Cảnh báo từ khóa rủi ro: [việc nhẹ lương cao, không cần đến công ty, chuyển khoản trước, đặt cọc, phí giữ chỗ]; Mức lương bất thường (>30 triệu) cho vị trí không yêu cầu kinh nghiệm', NULL, NULL, 0, '2026-12-10 10:15:00'),

-- 1 Tin bị từ chối (REJECTED) mẫu
(14, 4, 6, 'Tuyển thợ phụ xưởng may gấp (Thiếu thông tin lương)',
 'Cần người đi làm ngay, liên hệ số điện thoại cá nhân.',
 'Chăm chỉ.',
 'Trao đổi trực tiếp.',
 'FULL_TIME', NULL, NULL, 1, 5, 'Bình Dương', 'Thuận An', 'KCN VSIP 1, Thuận An, Bình Dương', 10.9167000, 106.7185000, 1, 0, 'NONE', NULL, NULL, 0, '2027-01-30', 'REJECTED', 'Mô tả công việc quá sơ sài, chưa nêu rõ mức lương tối thiểu và chế độ làm việc theo quy định.', NULL, 1, '2026-11-28 15:00:00', 8, '2026-11-27 11:00:00');

-- ----------------------------------------------------------------------------
-- 8. JOB SKILLS (is_required = 1 là kỹ năng bắt buộc, 0 là ưu tiên)
-- ----------------------------------------------------------------------------
INSERT INTO job_skills (job_id, skill_id, is_required) VALUES
-- Job 1: Kho vận & Đóng gói (Nguyễn Văn An có 1,2,20 -> thiếu 5 An toàn lao động)
(1, 1, 1), (1, 2, 1), (1, 20, 0), (1, 5, 0),
-- Job 2: Lái xe nâng & Quản lý tồn kho (An có 2 -> thiếu 3 Lái xe nâng, 4 Quản lý kho phần mềm, 5 An toàn lao động -> gợi ý khóa học!)
(2, 3, 1), (2, 4, 1), (2, 2, 1), (2, 5, 0),
-- Job 3: Bán hàng & Thu ngân Siêu thị
(3, 12, 1), (3, 13, 1), (3, 20, 0),
-- Job 4: Kiểm kê & Nhập liệu Kho (An có 2 -> thiếu 18 Tin học văn phòng, 4 Quản lý kho phần mềm)
(4, 2, 1), (4, 18, 1), (4, 4, 0),
-- Job 5: Công nhân Lắp ráp Điện tử
(5, 6, 1), (5, 7, 0), (5, 20, 1),
-- Job 6: Thợ CNC & Cơ khí
(6, 8, 1), (6, 9, 1), (6, 5, 1),
-- Job 7: Công nhân May công nghiệp
(7, 11, 1), (7, 7, 0),
-- Job 8: Công nhân QC & Đóng gói
(8, 1, 1), (8, 7, 1),
-- Job 9: Bảo vệ Kho bãi
(9, 19, 1), (9, 5, 1), (9, 20, 0),
-- Job 10: Giao hàng Xe máy
(10, 17, 1), (10, 13, 0), (10, 1, 0),
-- Job 11: Thời vụ siêu thị
(11, 1, 1), (11, 20, 0),
-- Job 12: Thợ Điện công nghiệp
(12, 10, 1), (12, 5, 1);

-- ----------------------------------------------------------------------------
-- 9. APPLICATIONS (15 đơn trải đều 5 trạng thái để thống kê & biểu đồ sinh động)
-- ----------------------------------------------------------------------------
INSERT INTO applications (id, job_id, seeker_id, status, match_score, skill_score, distance_score, salary_score, distance_km, auto_filter_passed, auto_filter_summary, cover_note, employer_note, applied_at, updated_at) VALUES
(1, 1, 1, 'INTERVIEW', 88.4, 83.3, 86.2, 100.0, 12.2, 1, 'Đạt đủ tiêu chí lọc tự động', 'Tôi có 3 năm kinh nghiệm kiểm kho và đóng gói, mong muốn được phỏng vấn đi làm sớm.', 'Hồ sơ rất phù hợp, mời ứng viên đến phỏng vấn trực tiếp tại kho.', '2026-10-10 09:30:00', '2026-10-12 10:00:00'),
(2, 4, 1, 'VIEWED', 74.5, 40.0, 100.0, 92.5, 1.2, 1, 'Đạt đủ tiêu chí lọc tự động', 'Nhà tôi ngay gần Cầu Giấy, rất thuận tiện đi làm giờ hành chính.', 'Đã xem hồ sơ, đang đối chiếu lịch phỏng vấn tuần tới.', '2026-10-22 14:15:00', '2026-10-23 09:00:00'),
(3, 10, 1, 'SUBMITTED', 71.2, 33.3, 100.0, 100.0, 0.4, 1, 'Đạt đủ tiêu chí lọc tự động', 'Tôi muốn ứng tuyển thêm vị trí giao nhận khu vực Cầu Giấy.', NULL, '2026-11-15 10:00:00', '2026-11-15 10:00:00'),
(4, 3, 6, 'ACCEPTED', 98.5, 100.0, 95.0, 100.0, 1.2, 1, 'Đạt đủ tiêu chí lọc tự động', 'Em có kinh nghiệm thu ngân POS và thành thạo Excel, có thể nhận việc ngay.', 'Ứng viên phỏng vấn rất tốt, đồng ý tiếp nhận làm việc chính thức.', '2026-10-16 10:00:00', '2026-10-20 15:00:00'),
(5, 6, 3, 'ACCEPTED', 99.1, 100.0, 97.0, 100.0, 1.0, 1, 'Đạt đủ tiêu chí lọc tự động', 'Tôi có 5 năm kinh nghiệm hàn và vận hành máy CNC, ở ngay Yên Phong.', 'Tay nghề vững, nhận việc từ đầu tháng 11.', '2026-10-19 08:30:00', '2026-10-25 14:00:00'),
(6, 7, 4, 'ACCEPTED', 99.4, 100.0, 98.0, 100.0, 0.8, 1, 'Đạt đủ tiêu chí lọc tự động', 'Tôi thành thạo máy 1 kim và vắt sổ 4 năm, mong được vào chuyền sớm.', 'Test tay nghề đạt loại giỏi, nhận việc ngay.', '2026-10-23 09:00:00', '2026-10-28 11:00:00'),
(7, 9, 5, 'ACCEPTED', 95.2, 100.0, 84.0, 100.0, 6.3, 1, 'Đạt đủ tiêu chí lọc tự động', 'Tôi là bộ đội xuất ngũ, có kinh nghiệm bảo vệ nhà máy 7 năm.', 'Lý lịch tốt, tác phong kỷ luật, đã nhận việc.', '2026-11-02 10:20:00', '2026-11-06 16:00:00'),
(8, 5, 8, 'ACCEPTED', 82.0, 100.0, 40.0, 100.0, 48.0, 0, 'Chưa đạt: Khoảng cách vượt giới hạn 35km (ứng viên đồng ý ở ký túc xá)', 'Em sẵn sàng ở ký túc xá của nhà máy tại Yên Phong.', 'Ứng viên đồng ý ở KTX, tay nghề QC tốt -> Nhận việc.', '2026-10-26 11:00:00', '2026-11-02 09:30:00'),
(9, 8, 10, 'INTERVIEW', 86.5, 70.0, 90.0, 100.0, 5.2, 1, 'Đạt đủ tiêu chí lọc tự động', 'Tôi có 3 năm kinh nghiệm đóng gói sản phẩm, mong được phỏng vấn.', 'Mời phỏng vấn sáng thứ 5 tại văn phòng nhân sự.', '2026-11-11 08:45:00', '2026-11-14 14:00:00'),
(10, 10, 9, 'INTERVIEW', 85.0, 75.0, 80.0, 100.0, 7.8, 1, 'Đạt đủ tiêu chí lọc tự động', 'Em có xe máy riêng, rành đường Hà Nội, sẵn sàng làm việc ngay.', 'Mời phỏng vấn trao đổi khu vực giao hàng.', '2026-11-08 13:00:00', '2026-11-12 10:00:00'),
(11, 5, 9, 'VIEWED', 65.5, 45.0, 55.0, 100.0, 28.5, 1, 'Đạt đủ tiêu chí lọc tự động', 'Em muốn đăng ký làm công nhân lắp ráp tại nhà máy.', 'Đã xem hồ sơ.', '2026-11-18 15:00:00', '2026-11-19 09:00:00'),
(12, 2, 7, 'REJECTED', 48.0, 35.0, 10.0, 100.0, 615.0, 0, 'Chưa đạt: Khoảng cách quá xa (615km), thiếu chứng chỉ lái xe nâng', 'Tôi muốn ứng tuyển vị trí kho vận.', 'Rất tiếc vị trí yêu cầu làm trực tiếp tại Hà Nội và có chứng chỉ lái xe nâng.', '2026-10-25 10:00:00', '2026-10-27 16:00:00'),
(13, 3, 2, 'REJECTED', 69.0, 85.0, 5.0, 100.0, 1140.0, 0, 'Chưa đạt: Khoảng cách vượt giới hạn 15km (khác tỉnh thành)', 'Em nộp nhầm chi nhánh Hà Nội.', 'Cảm ơn bạn, chi nhánh này tuyển tại Hà Nội.', '2026-10-20 11:00:00', '2026-10-21 08:30:00'),
(14, 1, 5, 'SUBMITTED', 74.0, 45.0, 86.0, 100.0, 6.3, 1, 'Đạt đủ tiêu chí lọc tự động', 'Tôi ở gần Đông Anh, mong muốn ứng tuyển thêm vị trí kho vận.', NULL, '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
(15, 7, 10, 'INTERVIEW', 72.0, 40.0, 90.0, 100.0, 5.2, 1, 'Đạt đủ tiêu chí lọc tự động', 'Tôi muốn học việc may và làm lâu dài tại công ty.', 'Mời đến trao đổi lớp đào tạo may đầu vào.', '2026-12-02 14:30:00', '2026-12-05 10:00:00');

-- ----------------------------------------------------------------------------
-- 10. INTERVIEWS (4 lịch phỏng vấn)
-- ----------------------------------------------------------------------------
INSERT INTO interviews (id, application_id, scheduled_at, interview_type, location_or_link, interviewer_name, interviewer_phone, notes, status) VALUES
(1, 1, '2026-12-18 09:00:00', 'IN_PERSON', 'Phòng Nhân sự Tầng 2 - Kho LogiVina, KCN Quang Minh, Đông Anh, Hà Nội', 'Anh Nguyễn Quốc Hưng', '0902000002', 'Vui lòng mang theo CCCD bản gốc để đối chiếu. Có xe buýt công ty đón tại cổng Công viên Cầu Giấy lúc 08:15.', 'SCHEDULED'),
(2, 9, '2026-12-19 08:30:00', 'IN_PERSON', 'Cổng bảo vệ số 1 - Công ty May Bình Dương, KCN VSIP 1, Thuận An', 'Chị Lê Mỹ Linh (Phòng Nhân sự)', '0902000005', 'Mang theo hồ sơ cơ bản, phỏng vấn trực tiếp và tham quan xưởng.', 'SCHEDULED'),
(3, 10, '2026-12-17 14:00:00', 'ONLINE', 'https://meet.google.com/ansinh-giaohang-hn', 'Anh Hoàng (Quản lý bưu cục)', '0902000002', 'Trao đổi nhanh qua video 15 phút về tuyến đường giao hàng.', 'SCHEDULED'),
(4, 15, '2026-12-20 09:30:00', 'IN_PERSON', 'Trung tâm đào tạo nội bộ - Công ty May Bình Dương, KCN VSIP 1', 'Anh Trần Minh Đức', '0902000005', 'Phỏng vấn và xếp lịch đào tạo tay nghề may miễn phí 2 tuần.', 'SCHEDULED');

-- ----------------------------------------------------------------------------
-- 11. MESSAGES (Tin nhắn mẫu giữa Người lao động & Doanh nghiệp)
-- ----------------------------------------------------------------------------
INSERT INTO messages (id, sender_id, receiver_id, application_id, content, is_read, created_at) VALUES
(1, 2, 8, 1, 'Chào anh An, công ty LogiVina đã xem hồ sơ của anh và rất ấn tượng với 3 năm kinh nghiệm kho vận. Công ty đã xếp lịch phỏng vấn cho anh vào 09:00 ngày 18/12/2026.', 1, '2026-12-08 10:05:00'),
(2, 8, 2, 1, 'Em cảm ơn anh Hưng ạ! Cho em hỏi từ Cầu Giấy đi xe đưa đón của công ty mình đứng ở điểm nào ạ?', 1, '2026-12-08 10:20:00'),
(3, 2, 8, 1, 'Xe đưa đón biển số 29B-567.89 dừng đón lúc 08:15 ngay trước cổng chính Công viên Cầu Giấy nhé anh. Khi tới anh cứ gọi số 0902000002.', 0, '2026-12-08 10:25:00'),
(4, 4, 8, 2, 'Chào anh An, An Tâm Mart đã tiếp nhận hồ sơ vị trí Kiểm kê kho Cầu Giấy. Nếu anh bổ sung thêm thao tác Excel cơ bản thì sẽ rất thuận lợi khi thử việc ạ.', 0, '2026-12-09 09:15:00'),
(5, 5, 17, 9, 'Chào chị Quỳnh, Công ty May Bình Dương mời chị đến phỏng vấn vị trí QC & Đóng gói lúc 08:30 ngày 19/12.', 1, '2026-12-09 14:10:00'),
(6, 17, 5, 9, 'Dạ vâng, em xác nhận sẽ đến đúng giờ ạ. Cảm ơn quý công ty!', 1, '2026-12-09 14:30:00');

-- ----------------------------------------------------------------------------
-- 12. NOTIFICATIONS
-- ----------------------------------------------------------------------------
INSERT INTO notifications (id, user_id, type, title, content, link_url, is_read, created_at) VALUES
(1, 8, 'VERIFICATION', 'Hồ sơ thất nghiệp đã được xác minh', 'Cán bộ quản lý đã xác minh thành công minh chứng BHTN của bạn. Hồ sơ được gắn nhãn ưu tiên hỗ trợ.', '/seeker.html#profile', 1, '2026-09-18 10:05:00'),
(2, 8, 'INTERVIEW_SCHEDULED', 'Bạn có lịch phỏng vấn mới!', 'Công ty LogiVina mời bạn phỏng vấn vị trí Nhân viên Kho vận vào lúc 09:00 ngày 18/12/2026.', '/seeker.html#applications', 0, '2026-12-08 10:00:00'),
(3, 8, 'NEW_MESSAGE', 'Tin nhắn mới từ LogiVina', 'Anh Nguyễn Quốc Hưng vừa gửi thông tin điểm đón xe buýt phỏng vấn cho bạn.', '/seeker.html#messages', 0, '2026-12-08 10:25:00'),
(4, 2, 'JOB_MODERATION', 'Tin tuyển dụng đã được duyệt', 'Tin "Nhân viên Kho vận & Đóng gói hàng hóa" đã được kiểm duyệt và hiển thị công khai.', '/employer.html#jobs', 1, '2026-10-05 09:05:00'),
(5, 2, 'APPLICATION_STATUS', 'Có ứng viên mới ứng tuyển', 'Ứng viên Hoàng Văn Hải (độ phù hợp 74%) vừa nộp đơn vào tin Nhân viên Kho vận.', '/employer.html#applications', 0, '2026-12-01 09:05:00'),
(6, 1, 'SYSTEM', 'Có 3 tin tuyển dụng chờ kiểm duyệt', 'Hệ thống ghi nhận 3 tin tuyển dụng mới (trong đó 1 tin có cảnh báo dấu hiệu lừa đảo) cần kiểm duyệt.', '/admin.html#moderation', 0, '2026-12-10 10:20:00'),
(7, 1, 'SYSTEM', 'Hồ sơ doanh nghiệp & người thất nghiệp chờ xác minh', 'Hiện có 1 doanh nghiệp chờ xác thực GPKD và 2 hồ sơ người thất nghiệp chờ xác minh.', '/admin.html#employers', 0, '2026-12-10 10:25:00');

-- ----------------------------------------------------------------------------
-- 13. COURSES (10 khóa học nghề miễn phí / hỗ trợ thẻ học nghề BHTN)
-- ----------------------------------------------------------------------------
INSERT INTO courses (id, title, provider_name, description, format, province, address, duration_weeks, tuition_fee, is_bhtn_supported, registration_url, is_active) VALUES
(1, 'Đào tạo & Cấp chứng chỉ Vận hành Xe nâng hàng an toàn', 'Trung tâm Dịch vụ Việc làm Hà Nội', 'Thực hành trực tiếp trên xe nâng điện & xe nâng dầu, học quy tắc an toàn kho bãi và thi cấp chứng chỉ nghề có giá trị toàn quốc.', 'OFFLINE', 'Hà Nội', 'Số 215 Trung Kính, Cầu Giấy, Hà Nội', 4, 0, 1, 'https://vieclamhanoi.net/hoc-nghe-xe-nang', 1),
(2, 'Quản lý Kho hiện đại & Phần mềm Kiểm kê WMS / Excel', 'Trường Cao đẳng Nghề Công nghiệp Hà Nội', 'Hướng dẫn sử dụng máy quét mã vạch, lập phiếu xuất nhập tồn trên Excel và phần mềm quản lý kho thông dụng.', 'HYBRID', 'Hà Nội', 'Số 131 Thái Thịnh, Đống Đa, Hà Nội', 3, 0, 1, 'https://hnivc.edu.vn/khoa-hoc-kho-van', 1),
(3, 'Huấn luyện An toàn Lao động & PCCC cơ bản tại nhà máy', 'Trung tâm Huấn luyện An toàn Lao động Quốc gia', 'Khóa học ngắn hạn trực tuyến giúp người lao động nắm quy trình bảo hộ, xử lý sự cố cháy nổ và cấp thẻ an toàn nhóm 3.', 'ONLINE', 'Toàn quốc', 'Học trực tuyến qua Zoom / Video', 1, 0, 1, 'https://antoanlaodong.gov.vn/khoa-hoc', 1),
(4, 'Tin học Văn phòng Thực hành cho Lao động chuyển đổi nghề', 'Trung tâm GDNN - GDTX Quận Cầu Giấy', 'Thực hành Word, Excel từ con số 0: lập bảng chấm công, kiểm kê hàng hóa, gửi email và tạo CV điện tử.', 'HYBRID', 'Hà Nội', 'Số 68 Nguyễn Phong Sắc, Cầu Giấy, Hà Nội', 4, 0, 1, 'https://gdnn-caugiay.edu.vn/tin-hoc', 1),
(5, 'Kỹ năng Bán hàng, Thu ngân POS & Chăm sóc khách hàng', 'Trung tâm Dịch vụ Việc làm TP.HCM', 'Đào tạo thực chiến kỹ năng tư vấn, sử dụng máy tính tiền siêu thị, xử lý khiếu nại và tác phong chuyên nghiệp.', 'OFFLINE', 'TP. Hồ Chí Minh', 'Số 153 Xô Viết Nghệ Tĩnh, Bình Thạnh, TP.HCM', 3, 0, 1, 'https://vieclamhcm.net/ban-hang-pos', 1),
(6, 'Kỹ thuật May Công nghiệp cấp tốc (1 kim & Vắt sổ)', 'Trường Trung cấp Nghề Bình Dương', 'Cam kết 90% thời gian thực hành trên máy may công nghiệp, giới thiệu việc làm ngay tại các KCN VSIP sau tốt nghiệp.', 'OFFLINE', 'Bình Dương', 'Đại lộ Bình Dương, TP. Thuận An, Bình Dương', 6, 0, 1, 'https://nghebinhduong.edu.vn/may-cong-nghiep', 1),
(7, 'Đào tạo Thợ Hàn Điện - Hàn MIG & Đọc bản vẽ cơ khí', 'Trường Cao đẳng Cơ điện Bắc Ninh', 'Học kỹ thuật hàn kết cấu, vận hành máy gia công CNC cơ bản và bảo dưỡng thiết bị xưởng.', 'OFFLINE', 'Bắc Ninh', 'Khu vực TP. Bắc Ninh, Tỉnh Bắc Ninh', 8, 500000, 1, 'https://codienbacninh.edu.vn/han-cnc', 1),
(8, 'Sửa chữa Điện Dân dụng & Bảo trì Tòa nhà', 'Trung tâm Dạy nghề Thanh Xuân', 'Thực hành đấu nối mạch điện, sửa chữa thiết bị gia dụng, bảo trì hệ thống điện chiếu sáng nhà xưởng.', 'OFFLINE', 'Hà Nội', 'Số 83 Triều Khúc, Thanh Xuân, Hà Nội', 6, 0, 1, 'https://daynghethanhxuan.vn/dien-dan-dung', 1),
(9, 'Nghiệp vụ Kiểm tra Chất lượng Sản phẩm (QC) Nhà máy', 'Học viện Đào tạo Sản xuất Tinh gọn VN', 'Học quy trình kiểm ngoại quan, lập báo cáo lỗi sản phẩm và tiêu chuẩn 5S tại nhà máy điện tử & may mặc.', 'ONLINE', 'Toàn quốc', 'Học trực tuyến có giảng viên hướng dẫn', 2, 0, 1, 'https://daotaoqc.vn/qc-co-ban', 1),
(10, 'Kỹ thuật Pha chế Đồ uống & Phụ bếp Nhà hàng', 'Trường Trung cấp Du lịch & Khách sạn Saigontourist', 'Học pha chế trà sữa, cà phê máy, nước ép và sơ chế món ăn đạt chuẩn vệ sinh an toàn thực phẩm.', 'OFFLINE', 'TP. Hồ Chí Minh', 'Số 23/8 Hoàng Việt, Quận Tân Bình, TP.HCM', 4, 800000, 1, 'https://sthc.edu.vn/pha-che-bep', 1);

-- ----------------------------------------------------------------------------
-- 14. COURSE SKILLS
-- ----------------------------------------------------------------------------
INSERT INTO course_skills (course_id, skill_id) VALUES
(1, 3), (1, 5),
(2, 4), (2, 2), (2, 18),
(3, 5),
(4, 18),
(5, 12), (5, 13),
(6, 11), (6, 7),
(7, 8), (7, 9), (7, 5),
(8, 10), (8, 5),
(9, 7), (9, 6),
(10, 14), (10, 15);

-- ----------------------------------------------------------------------------
-- 15. COURSE ENROLLMENTS
-- ----------------------------------------------------------------------------
INSERT INTO course_enrollments (id, course_id, seeker_id, status, enrolled_at) VALUES
(1, 3, 1, 'COMPLETED', '2026-10-01 09:00:00'),
(2, 5, 2, 'IN_PROGRESS', '2026-11-05 14:00:00'),
(3, 9, 10, 'REGISTERED', '2026-11-20 10:00:00');
