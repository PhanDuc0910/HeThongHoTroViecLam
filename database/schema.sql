-- ============================================================================
-- HỆ THỐNG HỖ TRỢ TÌM KIẾM VÀ QUẢN LÝ VIỆC LÀM CHO NGƯỜI THẤT NGHIỆP
-- Thương hiệu: ViệcLàmAnSinh
-- File: database/schema.sql
-- Tương thích: MySQL 8.x & MariaDB (XAMPP)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS unemployment_support_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE unemployment_support_db;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS course_enrollments;
DROP TABLE IF EXISTS course_skills;
DROP TABLE IF EXISTS courses;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS messages;
DROP TABLE IF EXISTS interviews;
DROP TABLE IF EXISTS applications;
DROP TABLE IF EXISTS job_skills;
DROP TABLE IF EXISTS job_postings;
DROP TABLE IF EXISTS seeker_skills;
DROP TABLE IF EXISTS employer_profiles;
DROP TABLE IF EXISTS job_seeker_profiles;
DROP TABLE IF EXISTS skills;
DROP TABLE IF EXISTS industries;
DROP TABLE IF EXISTS users;

SET FOREIGN_KEY_CHECKS = 1;

-- 1. Tài khoản dùng chung (3 vai trò RBAC: JOB_SEEKER, EMPLOYER, ADMIN)
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    role VARCHAR(30) NOT NULL COMMENT 'JOB_SEEKER, EMPLOYER, ADMIN',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE, LOCKED',
    lock_reason VARCHAR(500) NULL,
    avatar_url VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_phone UNIQUE (phone),
    INDEX idx_users_role_status (role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Danh mục ngành nghề
CREATE TABLE industries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500) NULL,
    CONSTRAINT uk_industries_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Danh mục kỹ năng nghề chuẩn hóa
CREATE TABLE skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(80) NOT NULL,
    description VARCHAR(500) NULL,
    CONSTRAINT uk_skills_name UNIQUE (name),
    INDEX idx_skills_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Hồ sơ người thất nghiệp & thông tin xác minh CCCD/VNeID + minh chứng thất nghiệp
CREATE TABLE job_seeker_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    cccd_number VARCHAR(20) NULL,
    vneid_verified TINYINT(1) NOT NULL DEFAULT 0,
    vneid_verified_at DATETIME NULL,
    date_of_birth DATE NULL,
    gender VARCHAR(20) NULL COMMENT 'MALE, FEMALE, OTHER',
    province VARCHAR(100) NULL,
    district VARCHAR(100) NULL,
    ward VARCHAR(100) NULL,
    address_detail VARCHAR(255) NULL,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    education_level VARCHAR(30) NOT NULL DEFAULT 'HIGH_SCHOOL' COMMENT 'NONE, PRIMARY, SECONDARY, HIGH_SCHOOL, VOCATIONAL, COLLEGE, UNIVERSITY',
    experience_months INT NOT NULL DEFAULT 0,
    desired_industry_id BIGINT NULL,
    desired_job_title VARCHAR(200) NULL,
    expected_salary_min BIGINT NULL COMMENT 'VNĐ / tháng',
    desired_radius_km DOUBLE NOT NULL DEFAULT 15.0,
    bio TEXT NULL,
    work_history_json TEXT NULL COMMENT 'JSON mảng lịch sử công việc & chứng chỉ để tạo CV PDF',
    unemployment_start_date DATE NULL,
    unemployment_reason VARCHAR(500) NULL,
    receiving_bhtn TINYINT(1) NOT NULL DEFAULT 0,
    unemployment_proof_url VARCHAR(500) NULL,
    verification_status VARCHAR(30) NOT NULL DEFAULT 'UNSUBMITTED' COMMENT 'UNSUBMITTED, PENDING, VERIFIED, REJECTED',
    verification_note VARCHAR(500) NULL,
    verified_by BIGINT NULL,
    verified_at DATETIME NULL,
    is_seeking_job TINYINT(1) NOT NULL DEFAULT 1,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_seeker_user UNIQUE (user_id),
    CONSTRAINT uk_seeker_cccd UNIQUE (cccd_number),
    CONSTRAINT fk_seeker_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_seeker_industry FOREIGN KEY (desired_industry_id) REFERENCES industries (id) ON DELETE SET NULL,
    CONSTRAINT fk_seeker_verified_by FOREIGN KEY (verified_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_seeker_province (province),
    INDEX idx_seeker_verification (verification_status),
    INDEX idx_seeker_seeking (is_seeking_job)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Kỹ năng của người thất nghiệp
CREATE TABLE seeker_skills (
    seeker_profile_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    proficiency_level VARCHAR(20) NOT NULL DEFAULT 'BASIC' COMMENT 'BASIC, INTERMEDIATE, ADVANCED',
    PRIMARY KEY (seeker_profile_id, skill_id),
    CONSTRAINT fk_ss_seeker FOREIGN KEY (seeker_profile_id) REFERENCES job_seeker_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_ss_skill FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Hồ sơ doanh nghiệp & giấy phép kinh doanh
CREATE TABLE employer_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    company_name VARCHAR(255) NOT NULL,
    tax_code VARCHAR(30) NOT NULL,
    business_license_url VARCHAR(500) NULL,
    industry_id BIGINT NULL,
    company_size VARCHAR(60) NULL,
    contact_person VARCHAR(150) NULL,
    contact_phone VARCHAR(20) NULL,
    website VARCHAR(255) NULL,
    province VARCHAR(100) NULL,
    district VARCHAR(100) NULL,
    address_detail VARCHAR(255) NULL,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    description TEXT NULL,
    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, VERIFIED, REJECTED',
    verification_note VARCHAR(500) NULL,
    verified_by BIGINT NULL,
    verified_at DATETIME NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_employer_user UNIQUE (user_id),
    CONSTRAINT uk_employer_tax UNIQUE (tax_code),
    CONSTRAINT fk_employer_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_employer_industry FOREIGN KEY (industry_id) REFERENCES industries (id) ON DELETE SET NULL,
    CONSTRAINT fk_employer_verified_by FOREIGN KEY (verified_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_employer_status (verification_status),
    INDEX idx_employer_province (province)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Tin tuyển dụng & tiêu chí lọc ứng viên tự động
CREATE TABLE job_postings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employer_id BIGINT NOT NULL,
    industry_id BIGINT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    requirements TEXT NULL,
    benefits TEXT NULL,
    employment_type VARCHAR(30) NOT NULL DEFAULT 'FULL_TIME' COMMENT 'FULL_TIME, PART_TIME, SEASONAL, SHIFT',
    salary_min BIGINT NULL,
    salary_max BIGINT NULL,
    salary_negotiable TINYINT(1) NOT NULL DEFAULT 0,
    positions_count INT NOT NULL DEFAULT 1,
    province VARCHAR(100) NOT NULL,
    district VARCHAR(100) NULL,
    work_address VARCHAR(255) NOT NULL,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    no_experience_required TINYINT(1) NOT NULL DEFAULT 1,
    min_experience_months INT NOT NULL DEFAULT 0,
    min_education_level VARCHAR(30) NOT NULL DEFAULT 'NONE' COMMENT 'NONE, PRIMARY, SECONDARY, HIGH_SCHOOL, VOCATIONAL, COLLEGE, UNIVERSITY',
    auto_filter_max_distance_km DOUBLE NULL,
    auto_filter_min_match_score INT NULL,
    require_verified_unemployment TINYINT(1) NOT NULL DEFAULT 0,
    deadline DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_APPROVAL' COMMENT 'PENDING_APPROVAL, APPROVED, REJECTED, CLOSED',
    moderation_note VARCHAR(500) NULL,
    scam_warning_flags VARCHAR(500) NULL,
    moderated_by BIGINT NULL,
    moderated_at DATETIME NULL,
    views_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_job_employer FOREIGN KEY (employer_id) REFERENCES employer_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_job_industry FOREIGN KEY (industry_id) REFERENCES industries (id) ON DELETE SET NULL,
    CONSTRAINT fk_job_moderated_by FOREIGN KEY (moderated_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_job_status_province (status, province),
    INDEX idx_job_industry (industry_id),
    INDEX idx_job_no_exp (no_experience_required),
    INDEX idx_job_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Kỹ năng yêu cầu của tin tuyển dụng
CREATE TABLE job_skills (
    job_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    is_required TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (job_id, skill_id),
    CONSTRAINT fk_js_job FOREIGN KEY (job_id) REFERENCES job_postings (id) ON DELETE CASCADE,
    CONSTRAINT fk_js_skill FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Đơn ứng tuyển & kết quả chấm điểm Matching
CREATE TABLE applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id BIGINT NOT NULL,
    seeker_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED' COMMENT 'SUBMITTED, VIEWED, INTERVIEW, ACCEPTED, REJECTED',
    match_score DOUBLE NOT NULL DEFAULT 0.0,
    skill_score DOUBLE NOT NULL DEFAULT 0.0,
    distance_score DOUBLE NOT NULL DEFAULT 0.0,
    salary_score DOUBLE NOT NULL DEFAULT 0.0,
    distance_km DOUBLE NULL,
    auto_filter_passed TINYINT(1) NOT NULL DEFAULT 1,
    auto_filter_summary VARCHAR(500) NULL,
    cover_note TEXT NULL,
    employer_note VARCHAR(500) NULL,
    applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_application_job_seeker UNIQUE (job_id, seeker_id),
    CONSTRAINT fk_app_job FOREIGN KEY (job_id) REFERENCES job_postings (id) ON DELETE CASCADE,
    CONSTRAINT fk_app_seeker FOREIGN KEY (seeker_id) REFERENCES job_seeker_profiles (id) ON DELETE CASCADE,
    INDEX idx_app_status (status),
    INDEX idx_app_seeker (seeker_id),
    INDEX idx_app_job_score (job_id, match_score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Lịch phỏng vấn
CREATE TABLE interviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    scheduled_at DATETIME NOT NULL,
    interview_type VARCHAR(20) NOT NULL DEFAULT 'IN_PERSON' COMMENT 'IN_PERSON, ONLINE, PHONE',
    location_or_link VARCHAR(500) NOT NULL,
    interviewer_name VARCHAR(150) NULL,
    interviewer_phone VARCHAR(20) NULL,
    notes VARCHAR(500) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED' COMMENT 'SCHEDULED, COMPLETED, CANCELLED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_interview_app FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE,
    INDEX idx_interview_app (application_id),
    INDEX idx_interview_time (scheduled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Tin nhắn trực tiếp giữa Người lao động và Doanh nghiệp
CREATE TABLE messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sender_id BIGINT NOT NULL,
    receiver_id BIGINT NOT NULL,
    application_id BIGINT NULL,
    content TEXT NOT NULL,
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_msg_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_msg_receiver FOREIGN KEY (receiver_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_msg_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE SET NULL,
    INDEX idx_msg_pair (sender_id, receiver_id, created_at),
    INDEX idx_msg_receiver_unread (receiver_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. Thông báo hệ thống
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content VARCHAR(600) NOT NULL,
    link_url VARCHAR(255) NULL,
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notify_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_notify_user_unread (user_id, is_read, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. Danh mục khóa học nghề gợi ý theo kỹ năng còn thiếu
CREATE TABLE courses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    provider_name VARCHAR(200) NOT NULL,
    description TEXT NULL,
    format VARCHAR(20) NOT NULL DEFAULT 'OFFLINE' COMMENT 'OFFLINE, ONLINE, HYBRID',
    province VARCHAR(100) NULL,
    address VARCHAR(255) NULL,
    duration_weeks INT NOT NULL DEFAULT 4,
    tuition_fee BIGINT NOT NULL DEFAULT 0,
    is_bhtn_supported TINYINT(1) NOT NULL DEFAULT 1 COMMENT 'Hỗ trợ học nghề miễn phí qua Bảo hiểm thất nghiệp',
    registration_url VARCHAR(500) NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_courses_active_province (is_active, province)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. Kỹ năng mà mỗi khóa học đào tạo
CREATE TABLE course_skills (
    course_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    PRIMARY KEY (course_id, skill_id),
    CONSTRAINT fk_cs_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE,
    CONSTRAINT fk_cs_skill FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. Đăng ký tham gia khóa học nghề của người thất nghiệp
CREATE TABLE course_enrollments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    course_id BIGINT NOT NULL,
    seeker_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REGISTERED' COMMENT 'REGISTERED, IN_PROGRESS, COMPLETED',
    enrolled_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_enrollment_course_seeker UNIQUE (course_id, seeker_id),
    CONSTRAINT fk_enroll_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE,
    CONSTRAINT fk_enroll_seeker FOREIGN KEY (seeker_id) REFERENCES job_seeker_profiles (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
