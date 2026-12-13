-- ============================================================================
-- TẬP LỆNH KHỞI TẠO CƠ SỞ DỮ LIỆU QUẢN LÝ CHUNG CƯ BLUEMOON (MySQL 8)
-- Phiên bản: v3.3 — 2026-12-13 (G4) hợp nhất init + toàn bộ migration + seed
-- (v3.1: mã biên lai 20261210-uc02-transaction-code; v3.2: seed UC02; v3.3: seed UC03/UC05)
--
-- Dùng cho máy sạch: chỉ cần chạy đúng file này.
--   mysql --default-character-set=utf8mb4 -u root -p < database/init_database.sql
--
-- 17 bảng: users, households, residents, residence_changes, fees, payments,
--   payment_transactions, vehicles, vehicle_registrations, parking_cards,
--   utility_bills, feedbacks, equipment, technicians, maintenance_schedules,
--   maintenance_tasks, notifications.
--
-- Chạy lại nhiều lần vẫn không lỗi: CREATE TABLE IF NOT EXISTS, INSERT IGNORE,
-- khóa ngoại thêm sau khi kiểm tra information_schema.
-- File trong database/migrations/ giữ làm lịch sử; máy đang phát triển đã chạy
-- migration thì không cần chạy lại (xem database/README.md).
-- ============================================================================

CREATE DATABASE IF NOT EXISTS bluemoon_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE bluemoon_db;

-- ----------------------------------------------------------------------------
-- 1. Bảng tài khoản nhân viên và cư dân (users)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE,
    phone VARCHAR(20),
    role ENUM('ADMIN', 'MANAGER', 'ACCOUNTANT', 'TECHNICIAN', 'RESIDENT') NOT NULL DEFAULT 'MANAGER',
    status ENUM('ACTIVE', 'LOCKED') NOT NULL DEFAULT 'ACTIVE',
    resident_id INT NULL UNIQUE COMMENT 'Tài khoản cư dân gắn với nhân khẩu (nullable)',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. Bảng hộ gia đình / hộ khẩu (households)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS households (
    id INT AUTO_INCREMENT PRIMARY KEY,
    household_code VARCHAR(20) NOT NULL UNIQUE,
    apartment_number VARCHAR(20) NOT NULL,
    floor INT NOT NULL,
    area DECIMAL(8, 2) NOT NULL COMMENT 'Diện tích căn hộ (m2) dùng để tính phí dịch vụ & quản lý',
    owner_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    move_in_date DATE,
    status ENUM('ACTIVE', 'MOVED_OUT') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. Bảng nhân khẩu (residents)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS residents (
    id INT AUTO_INCREMENT PRIMARY KEY,
    household_id INT NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    date_of_birth DATE,
    gender ENUM('MALE', 'FEMALE', 'OTHER') DEFAULT 'OTHER',
    identity_card VARCHAR(20) UNIQUE COMMENT 'Số CCCD/CMND (có thể NULL với trẻ nhỏ)',
    relationship_to_owner VARCHAR(50) NOT NULL,
    occupation VARCHAR(100),
    hometown VARCHAR(150),
    residence_status ENUM('PERMANENT', 'TEMPORARY_RESIDENCE', 'TEMPORARY_ABSENCE', 'MOVED_OUT') NOT NULL DEFAULT 'PERMANENT',
    note TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_residents_household FOREIGN KEY (household_id) REFERENCES households(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tài khoản cư dân liên kết nhân khẩu; thêm sau khi bảng residents đã tồn tại.
-- Có kiểm tra information_schema để chạy lại file này không bị lỗi trùng khóa.
SET @has_fk_users_resident := (
    SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
      AND TABLE_NAME = 'users'
      AND CONSTRAINT_NAME = 'fk_users_resident'
);
SET @ddl_add_fk_users_resident := IF(@has_fk_users_resident = 0,
    'ALTER TABLE users ADD CONSTRAINT fk_users_resident FOREIGN KEY (resident_id) REFERENCES residents(id) ON DELETE SET NULL',
    'DO 0');
PREPARE stmt_fk_users_resident FROM @ddl_add_fk_users_resident;
EXECUTE stmt_fk_users_resident;
DEALLOCATE PREPARE stmt_fk_users_resident;

-- ----------------------------------------------------------------------------
-- 4. Bảng biến đổi nhân khẩu: tạm trú, tạm vắng, chuyển đến/đi (residence_changes)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS residence_changes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    resident_id INT NOT NULL,
    household_id INT NOT NULL,
    change_type ENUM('TEMPORARY_RESIDENCE', 'TEMPORARY_ABSENCE', 'MOVE_IN', 'MOVE_OUT') NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    destination_or_origin VARCHAR(255),
    reason TEXT,
    created_by INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_changes_resident FOREIGN KEY (resident_id) REFERENCES residents(id) ON DELETE CASCADE,
    CONSTRAINT fk_changes_household FOREIGN KEY (household_id) REFERENCES households(id) ON DELETE CASCADE,
    CONSTRAINT fk_changes_user FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. Bảng danh mục khoản thu / đợt đóng góp (fees)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS fees (
    id INT AUTO_INCREMENT PRIMARY KEY,
    fee_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    fee_type ENUM('SERVICE', 'MANAGEMENT', 'CONTRIBUTION', 'PARKING', 'UTILITY') NOT NULL,
    is_mandatory BOOLEAN NOT NULL DEFAULT TRUE COMMENT 'TRUE: bắt buộc hàng tháng, FALSE: đóng góp tự nguyện',
    calculation_method ENUM('PER_AREA', 'FIXED', 'BY_VEHICLE', 'BY_USAGE', 'VOLUNTARY') NOT NULL DEFAULT 'FIXED',
    unit_price DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT 'Đơn giá (VD: đồng/m2 hoặc số tiền cố định)',
    billing_month TINYINT,
    billing_year SMALLINT,
    start_date DATE,
    due_date DATE,
    description TEXT,
    status ENUM('OPEN', 'CLOSED') NOT NULL DEFAULT 'OPEN',
    created_by INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_fees_user FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. Bảng thu phí / nộp tiền của các hộ gia đình (payments)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    household_id INT NOT NULL,
    fee_id INT NOT NULL,
    amount_due DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    amount_paid DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    payment_date DATETIME,
    payment_method ENUM('CASH', 'BANK_TRANSFER') DEFAULT 'CASH',
    status ENUM('UNPAID', 'PARTIAL', 'PAID') NOT NULL DEFAULT 'UNPAID',
    collected_by INT,
    note TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_household_fee (household_id, fee_id),
    CONSTRAINT fk_payments_household FOREIGN KEY (household_id) REFERENCES households(id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_fee FOREIGN KEY (fee_id) REFERENCES fees(id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_collector FOREIGN KEY (collected_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 7. Bảng lịch sử giao dịch thanh toán (payment_transactions)
--    Mỗi lần nộp tiền là một dòng chờ duyệt; duyệt xong mới cộng vào payments.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payment_transactions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    transaction_code VARCHAR(30) NULL COMMENT 'Mã biên lai GD-<yyyyMM>-<id>',
    payment_id INT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    method ENUM('CASH', 'BANK_TRANSFER') NOT NULL DEFAULT 'CASH',
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    recorded_by INT NULL,
    approved_by INT NULL,
    approved_at DATETIME NULL,
    note TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_payment_transactions_code (transaction_code),
    INDEX idx_payment_transactions_payment_status (payment_id, status),
    CONSTRAINT fk_payment_transactions_payment
        FOREIGN KEY (payment_id) REFERENCES payments(id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_payment_transactions_recorded_by
        FOREIGN KEY (recorded_by) REFERENCES users(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE,
    CONSTRAINT fk_payment_transactions_approved_by
        FOREIGN KEY (approved_by) REFERENCES users(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 8. Bảng phương tiện gửi xe (vehicles)
--    Xe máy: 70.000đ/xe/tháng | Ô tô: 1.200.000đ/xe/tháng
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS vehicles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    household_id INT NOT NULL,
    vehicle_type ENUM('MOTORBIKE', 'CAR') NOT NULL,
    license_plate VARCHAR(20) NOT NULL UNIQUE,
    brand VARCHAR(50),
    monthly_fee DECIMAL(12, 2) NOT NULL,
    registered_date DATE,
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    note TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_vehicles_household FOREIGN KEY (household_id) REFERENCES households(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 9. Bảng yêu cầu đăng ký gửi xe (vehicle_registrations)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS vehicle_registrations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    household_id INT NOT NULL,
    vehicle_id INT NULL,
    license_plate VARCHAR(20) NOT NULL,
    vehicle_type ENUM('MOTORBIKE', 'CAR') NOT NULL,
    brand VARCHAR(50) NULL,
    owner_name VARCHAR(100) NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    reject_reason VARCHAR(500) NULL,
    requested_by INT NULL,
    processed_by INT NULL,
    processed_at DATETIME NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_vehicle_registrations_status_created (status, created_at),
    INDEX idx_vehicle_registrations_household (household_id),
    CONSTRAINT fk_vehicle_registrations_household FOREIGN KEY (household_id)
        REFERENCES households(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_vehicle_registrations_vehicle FOREIGN KEY (vehicle_id)
        REFERENCES vehicles(id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_vehicle_registrations_requested FOREIGN KEY (requested_by)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_vehicle_registrations_processed FOREIGN KEY (processed_by)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 10. Bảng thẻ gửi xe (parking_cards)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS parking_cards (
    id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id INT NOT NULL,
    card_code VARCHAR(30) NOT NULL,
    status ENUM('ACTIVE', 'LOCKED', 'REPLACED') NOT NULL DEFAULT 'ACTIVE',
    issued_date DATE NOT NULL,
    locked_reason VARCHAR(500) NULL,
    replaced_by_id INT NULL,
    note TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_parking_cards_code UNIQUE (card_code),
    INDEX idx_parking_cards_vehicle (vehicle_id),
    CONSTRAINT fk_parking_cards_vehicle FOREIGN KEY (vehicle_id)
        REFERENCES vehicles(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_parking_cards_replaced FOREIGN KEY (replaced_by_id)
        REFERENCES parking_cards(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 11. Bảng hóa đơn thu hộ điện, nước, internet (utility_bills)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS utility_bills (
    id INT AUTO_INCREMENT PRIMARY KEY,
    household_id INT NOT NULL,
    fee_id INT,
    service_type ENUM('ELECTRICITY', 'WATER', 'INTERNET') NOT NULL,
    billing_month TINYINT NOT NULL,
    billing_year SMALLINT NOT NULL,
    previous_index INT NOT NULL DEFAULT 0,
    current_index INT NOT NULL DEFAULT 0,
    usage_amount INT NOT NULL DEFAULT 0,
    total_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    provider_name VARCHAR(100),
    payment_status ENUM('UNPAID', 'PAID') NOT NULL DEFAULT 'UNPAID',
    paid_at DATETIME,
    note TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_utility_period (household_id, service_type, billing_month, billing_year),
    CONSTRAINT fk_utility_household FOREIGN KEY (household_id) REFERENCES households(id) ON DELETE CASCADE,
    CONSTRAINT fk_utility_fee FOREIGN KEY (fee_id) REFERENCES fees(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 12. Bảng phản ánh, yêu cầu dịch vụ (feedbacks)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS feedbacks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    household_id INT NOT NULL,
    resident_id INT NULL,
    category ENUM('ELECTRICITY', 'WATER', 'INTERNET', 'ELEVATOR',
                  'CLEANING', 'SECURITY', 'PARKING', 'OTHER')
        NOT NULL DEFAULT 'OTHER',
    priority ENUM('LOW', 'MEDIUM', 'HIGH', 'URGENT') NOT NULL DEFAULT 'MEDIUM',
    content TEXT NOT NULL,
    status ENUM('NEW', 'IN_PROGRESS', 'RESOLVED', 'REJECTED') NOT NULL DEFAULT 'NEW',
    response TEXT NULL,
    responded_by INT NULL,
    responded_at DATETIME NULL,
    merged_into_id INT NULL,
    attachment_url VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_feedbacks_status_created (status, created_at),
    INDEX idx_feedbacks_household (household_id),
    CONSTRAINT fk_feedbacks_household FOREIGN KEY (household_id)
        REFERENCES households(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_feedbacks_resident FOREIGN KEY (resident_id)
        REFERENCES residents(id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_feedbacks_responder FOREIGN KEY (responded_by)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_feedbacks_merged FOREIGN KEY (merged_into_id)
        REFERENCES feedbacks(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 13. Bảng thiết bị cần bảo trì (equipment)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS equipment (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    location VARCHAR(255),
    status ENUM('ACTIVE', 'BROKEN', 'MAINTENANCE') NOT NULL,
    installed_at DATE,
    note TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 14. Bảng hồ sơ nhân viên kỹ thuật (technicians)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS technicians (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    specialty VARCHAR(150),
    phone VARCHAR(20),
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    user_id INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_technicians_user_id UNIQUE (user_id),
    CONSTRAINT fk_technicians_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 15. Bảng lịch bảo trì định kỳ (maintenance_schedules)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS maintenance_schedules (
    id INT AUTO_INCREMENT PRIMARY KEY,
    equipment_id INT NOT NULL,
    planned_date DATE NOT NULL,
    frequency ENUM('MONTHLY', 'QUARTERLY', 'HALF_YEARLY', 'YEARLY')
        NOT NULL DEFAULT 'MONTHLY',
    note TEXT,
    status ENUM('PLANNED', 'DONE', 'CANCELLED') NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_maintenance_schedules_equipment_id (equipment_id),
    CONSTRAINT fk_maintenance_schedules_equipment
        FOREIGN KEY (equipment_id) REFERENCES equipment(id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 16. Bảng công việc bảo trì, sự cố (maintenance_tasks)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS maintenance_tasks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    equipment_id INT NOT NULL,
    schedule_id INT NULL,
    technician_id INT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    priority ENUM('LOW', 'MEDIUM', 'HIGH', 'URGENT') NOT NULL DEFAULT 'MEDIUM',
    start_date DATE,
    end_date DATE,
    status ENUM('PENDING', 'IN_PROGRESS', 'DONE', 'CANCELLED') NOT NULL,
    result TEXT,
    accepted_by INT NULL,
    accepted_at DATETIME,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_maintenance_tasks_equipment_id (equipment_id),
    INDEX idx_maintenance_tasks_technician_status (technician_id, status),
    CONSTRAINT fk_maintenance_tasks_equipment
        FOREIGN KEY (equipment_id) REFERENCES equipment(id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT fk_maintenance_tasks_schedule
        FOREIGN KEY (schedule_id) REFERENCES maintenance_schedules(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE,
    CONSTRAINT fk_maintenance_tasks_technician
        FOREIGN KEY (technician_id) REFERENCES technicians(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE,
    CONSTRAINT fk_maintenance_tasks_accepted_by
        FOREIGN KEY (accepted_by) REFERENCES users(id)
        ON DELETE SET NULL
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 17. Bảng thông báo trong ứng dụng (notifications)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    type VARCHAR(30) NOT NULL,
    title VARCHAR(150) NOT NULL,
    content TEXT NULL,
    link VARCHAR(255) NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notifications_user_read (user_id, is_read),
    INDEX idx_notifications_user_created (user_id, created_at),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- DỮ LIỆU MẪU BAN ĐẦU ĐỂ KIỂM THỬ VÀ DEMO (đã gộp seed UC01 + UC04)
-- Thứ tự chèn theo khóa ngoại: hộ → nhân khẩu → tài khoản → phần còn lại.
-- Dùng INSERT IGNORE + id cố định nên chạy lại không tạo bản ghi trùng.
-- ============================================================================

INSERT IGNORE INTO households (id, household_code, apartment_number, floor, area, owner_name, phone, move_in_date, status) VALUES
(1, 'BM-0601', '601', 6, 75.50, 'Phạm Văn Thái', '0981112233', '2023-05-10', 'ACTIVE'),
(2, 'BM-1002', '1002', 10, 92.00, 'Hồ Tú Toàn', '0982223344', '2023-06-15', 'ACTIVE'),
(3, 'BM-1504', '1504', 15, 110.00, 'Vũ Kim Thu', '0983334455', '2024-01-20', 'ACTIVE'),
(4, 'BM-K101', 'Kiot 01', 1, 60.00, 'Ngô Quang Minh', '0984445566', '2023-04-01', 'ACTIVE'),
(5, 'BM-0803', '803', 8, 82.00, 'Nguyễn Minh An', '0985556677', '2024-02-12', 'ACTIVE'),
(6, 'BM-1201', '1201', 12, 95.50, 'Trần Thu Trang', '0986667788', '2024-03-08', 'ACTIVE'),
(7, 'BM-1802', '1802', 18, 88.00, 'Đặng Quốc Bảo', '0987778899', '2024-05-20', 'ACTIVE'),
(8, 'BM-2006', '2006', 20, 105.00, 'Lưu Thanh Hà', '0988889900', '2024-08-01', 'ACTIVE');

INSERT IGNORE INTO residents (id, household_id, full_name, date_of_birth, gender, identity_card, relationship_to_owner, occupation, hometown, residence_status) VALUES
(1, 1, 'Phạm Văn Thái', '1985-03-12', 'MALE', '001085012345', 'Chủ hộ', 'Kỹ sư xây dựng', 'Hà Nội', 'PERMANENT'),
(2, 1, 'Nguyễn Thị Lan', '1988-07-24', 'FEMALE', '001188054321', 'Vợ', 'Giáo viên', 'Nam Định', 'PERMANENT'),
(3, 1, 'Phạm Minh Khôi', '2016-09-05', 'MALE', NULL, 'Con', 'Học sinh', 'Hà Nội', 'PERMANENT'),
(4, 2, 'Hồ Tú Toàn', '1979-11-18', 'MALE', '001079098765', 'Chủ hộ', 'Kinh doanh', 'Nghệ An', 'PERMANENT'),
(5, 2, 'Lê Thu Hà', '1982-02-14', 'FEMALE', '001182067890', 'Vợ', 'Kế toán', 'Hà Nội', 'TEMPORARY_ABSENCE'),
(6, 3, 'Vũ Kim Thu', '1992-08-30', 'FEMALE', '001192011223', 'Chủ hộ', 'Nhân viên văn phòng', 'Hải Phòng', 'PERMANENT'),
(7, 4, 'Ngô Quang Minh', '1990-05-02', 'MALE', '001090033445', 'Chủ hộ', 'Chủ cửa hàng', 'Hà Nội', 'TEMPORARY_RESIDENCE'),
(8, 5, 'Nguyễn Minh An', '1987-04-16', 'MALE', '001087040008', 'Chủ hộ', 'Kiến trúc sư', 'Hà Nội', 'PERMANENT'),
(9, 5, 'Phạm Ngọc Mai', '1989-10-22', 'FEMALE', '001089100009', 'Vợ', 'Nhân viên ngân hàng', 'Thái Bình', 'TEMPORARY_RESIDENCE'),
(10, 6, 'Trần Thu Trang', '1984-06-11', 'FEMALE', '001084060010', 'Chủ hộ', 'Bác sĩ', 'Hà Nam', 'PERMANENT'),
(11, 6, 'Trần Gia Huy', '2012-01-19', 'MALE', NULL, 'Con', 'Học sinh', 'Hà Nội', 'PERMANENT'),
(12, 7, 'Đặng Quốc Bảo', '1991-12-03', 'MALE', '001091120012', 'Chủ hộ', 'Kỹ thuật viên', 'Bắc Ninh', 'PERMANENT'),
(13, 8, 'Lưu Thanh Hà', '1986-09-27', 'FEMALE', '001086090013', 'Chủ hộ', 'Giảng viên', 'Hải Dương', 'PERMANENT');

-- Mật khẩu demo của cả 5 tài khoản là 123456 (đã băm BCrypt, không lưu plaintext).
-- Đặt sau residents để tài khoản cư dân tham chiếu được resident_id = 1.
INSERT IGNORE INTO users (id, username, password, full_name, email, phone, role, status, resident_id) VALUES
(1, 'admin', '$2a$10$TzKYYuitqbdA8YGsTxbbCueLFEENQ.p4mEXs53UNZI92ub8L3c4Cm', 'Nguyễn Văn Quản Lý', 'admin@bluemoon.vn', '0901234567', 'ADMIN', 'ACTIVE', NULL),
(2, 'ketoan', '$2a$10$.CGkt5LevEGoqjBJzCr9xOCTlF8s9EKeLOWBl0nhzpoUcc/6oAq9O', 'Trần Thị Thu Ngân', 'ketoan@bluemoon.vn', '0912345678', 'ACCOUNTANT', 'ACTIVE', NULL),
(3, 'quanly', '$2a$10$8ZD5/DhIF6M/ayM.VFX.Ke2hPfXHkTPZiD82r.ap54dfLr7ejnJ2K', 'Lê Quang Huy', 'quanly@bluemoon.vn', '0923456789', 'MANAGER', 'ACTIVE', NULL),
(4, 'kythuat', '$2a$10$W/wskre34iLnAS/fRwOtvepIxmqoXNw5hJ57qsOklmV.39RLBB4im', 'Đỗ Minh Kỹ Thuật', 'kythuat@bluemoon.vn', '0934567890', 'TECHNICIAN', 'ACTIVE', NULL),
(5, 'cudan', '$2a$10$QVYUx1EqfbA0loAQtr/pLuKBBahoMuXvKbH6NU/nTFiNv7qTYKZs6', 'Phạm Văn Thái', 'cudan@bluemoon.vn', '0981112233', 'RESIDENT', 'ACTIVE', 1);

INSERT IGNORE INTO residence_changes (id, resident_id, household_id, change_type, start_date, end_date, destination_or_origin, reason, created_by) VALUES
(1, 5, 2, 'TEMPORARY_ABSENCE', '2026-10-01', '2026-12-31', 'TP. Hồ Chí Minh', 'Đi công tác dài hạn', 1),
(2, 7, 4, 'TEMPORARY_RESIDENCE', '2026-09-15', '2027-09-15', 'Thanh Xuân, Hà Nội', 'Thuê kiot kinh doanh và sinh sống', 1),
(3, 9, 5, 'TEMPORARY_RESIDENCE', '2026-11-01', '2027-10-31', 'Căn hộ BM-0803', 'Đăng ký tạm trú cùng gia đình', 1);

INSERT IGNORE INTO fees (id, fee_code, name, fee_type, is_mandatory, calculation_method, unit_price, billing_month, billing_year, start_date, due_date, description, status, created_by) VALUES
(1, 'DV-2026-10', 'Phí dịch vụ chung cư tháng 10/2026', 'SERVICE', TRUE, 'PER_AREA', 5000.00, 10, 2026, '2026-10-01', '2026-10-15', 'Phí vệ sinh, bảo dưỡng cảnh quan và an ninh chung cư (5.000đ/m2)', 'OPEN', 1),
(2, 'QL-2026-10', 'Phí quản lý chung cư tháng 10/2026', 'MANAGEMENT', TRUE, 'PER_AREA', 7000.00, 10, 2026, '2026-10-01', '2026-10-15', 'Phí quản lý vận hành chung cư BlueMoon (7.000đ/m2)', 'OPEN', 1),
(3, 'QUY-NGHEO-2026', 'Quỹ vì người nghèo năm 2026', 'CONTRIBUTION', FALSE, 'VOLUNTARY', 0.00, NULL, 2026, '2026-10-01', '2026-10-30', 'Khoản đóng góp tự nguyện phối hợp cùng tổ dân phố', 'OPEN', 1),
(4, 'QUY-BIENDAO-2026', 'Quỹ vì biển đảo Việt Nam 2026', 'CONTRIBUTION', FALSE, 'VOLUNTARY', 0.00, NULL, 2026, '2026-10-01', '2026-10-30', 'Khoản đóng góp tự nguyện ủng hộ biển đảo', 'OPEN', 1);

INSERT IGNORE INTO payments (id, household_id, fee_id, amount_due, amount_paid, payment_date, payment_method, status, collected_by, note) VALUES
(1, 1, 1, 377500.00, 377500.00, '2026-10-05 09:30:00', 'BANK_TRANSFER', 'PAID', 2, '75.5m2 x 5.000đ'),
(2, 1, 2, 528500.00, 528500.00, '2026-10-05 09:30:00', 'BANK_TRANSFER', 'PAID', 2, '75.5m2 x 7.000đ'),
(3, 1, 3, 0.00, 100000.00, '2026-10-06 14:15:00', 'CASH', 'PAID', 2, 'Hộ gia đình tự nguyện đóng góp'),
(4, 2, 1, 460000.00, 0.00, NULL, 'CASH', 'UNPAID', NULL, 'Chưa thanh toán phí dịch vụ tháng 10/2026');

INSERT IGNORE INTO vehicles (id, household_id, vehicle_type, license_plate, brand, monthly_fee, registered_date, status, note) VALUES
(1, 1, 'MOTORBIKE', '29E1-123.45', 'Honda Vision', 70000.00, '2024-01-10', 'ACTIVE', 'Gửi hầm B1'),
(2, 2, 'CAR', '30A-678.90', 'Toyota Vios', 1200000.00, '2024-03-01', 'ACTIVE', 'Gửi hầm B2');

INSERT IGNORE INTO utility_bills (id, household_id, fee_id, service_type, billing_month, billing_year, previous_index, current_index, usage_amount, total_amount, provider_name, payment_status, paid_at, note) VALUES
(1, 1, NULL, 'ELECTRICITY', 10, 2026, 1250, 1430, 180, 450000.00, 'EVN Hà Nội', 'PAID', '2026-10-12 10:00:00', 'Thu hộ tiền điện tháng 10/2026'),
(2, 1, NULL, 'WATER', 10, 2026, 310, 325, 15, 135000.00, 'Nước sạch Hà Đông', 'UNPAID', NULL, 'Thu hộ tiền nước tháng 10/2026'),
(3, 2, NULL, 'INTERNET', 10, 2026, 0, 0, 1, 220000.00, 'VNPT', 'UNPAID', NULL, 'Gói cước cố định hàng tháng');

-- ----- UC02: seed thu phí/công nợ/biên lai (seed/uc02.sql) -------------------
INSERT IGNORE INTO fees (id, fee_code, name, fee_type, is_mandatory, calculation_method, unit_price,
                         billing_month, billing_year, start_date, due_date, description, status, created_by) VALUES
(5, 'GUI-XE-2026-12', 'Phí gửi xe tháng 12/2026', 'PARKING', TRUE, 'BY_VEHICLE', 70000.00, 12, 2026,
 '2026-12-01', '2026-12-31', 'Phí gửi xe máy tháng 12/2026', 'OPEN', 1),
(6, 'DV-2026-12', 'Phí dịch vụ chung cư tháng 12/2026', 'SERVICE', TRUE, 'PER_AREA', 5000.00, 12, 2026,
 '2026-12-01', '2026-12-31', 'Phí vệ sinh, cảnh quan và an ninh tháng 12/2026', 'OPEN', 1);

INSERT IGNORE INTO payments (id, household_id, fee_id, amount_due, amount_paid, payment_date,
                             payment_method, status, collected_by, note) VALUES
(5, 1, 5, 70000.00, 0.00, NULL, 'CASH', 'UNPAID', NULL, 'Phí gửi xe tháng 12/2026'),
(6, 1, 6, 377500.00, 100000.00, '2026-12-05 10:00:00', 'BANK_TRANSFER', 'PARTIAL', 2,
 'Cư dân nộp một phần phí dịch vụ'),
(7, 2, 6, 460000.00, 0.00, NULL, 'CASH', 'UNPAID', NULL, 'Hộ 2 chưa nộp phí dịch vụ tháng 12/2026');

INSERT IGNORE INTO payment_transactions (id, transaction_code, payment_id, amount, method, paid_at,
                                         status, recorded_by, approved_by, approved_at, note) VALUES
(1, 'GD-202610-1', 1, 377500.00, 'BANK_TRANSFER', '2026-10-05 09:30:00', 'APPROVED', 2, 2,
 '2026-10-05 09:35:00', 'Thanh toán phí dịch vụ tháng 10'),
(2, 'GD-202610-2', 2, 528500.00, 'BANK_TRANSFER', '2026-10-05 09:30:00', 'APPROVED', 2, 2,
 '2026-10-05 09:35:00', 'Thanh toán phí quản lý tháng 10'),
(3, 'GD-202610-3', 3, 100000.00, 'CASH', '2026-10-06 14:15:00', 'APPROVED', 2, 2,
 '2026-10-06 14:20:00', 'Đóng góp tự nguyện'),
(4, 'GD-202610-4', 4, 460000.00, 'CASH', '2026-10-08 08:00:00', 'REJECTED', 2, 2,
 '2026-10-08 08:30:00', 'Sai số tiền, đề nghị nộp lại'),
(5, 'GD-202610-5', 4, 200000.00, 'BANK_TRANSFER', '2026-10-09 16:00:00', 'PENDING', 2, NULL,
 NULL, 'Hộ 2 nộp một phần'),
(6, 'GD-202612-6', 5, 70000.00, 'CASH', '2026-12-06 09:00:00', 'REJECTED', 5, 2,
 '2026-12-06 09:30:00', 'Thiếu chứng từ'),
(7, 'GD-202612-7', 5, 50000.00, 'BANK_TRANSFER', '2026-12-07 10:00:00', 'PENDING', 5, NULL,
 NULL, 'Cư dân tự nộp phí gửi xe'),
(8, 'GD-202612-8', 6, 100000.00, 'BANK_TRANSFER', '2026-12-05 10:00:00', 'APPROVED', 2, 2,
 '2026-12-05 10:10:00', 'Duyệt nộp một phần phí dịch vụ'),
(9, 'GD-202612-9', 6, 100000.00, 'CASH', '2026-12-08 15:00:00', 'PENDING', 5, NULL,
 NULL, 'Cư dân nộp thêm'),
(10, 'GD-202612-10', 7, 460000.00, 'BANK_TRANSFER', '2026-12-09 11:00:00', 'REJECTED', 2, 2,
 '2026-12-09 11:30:00', 'Chưa đối chiếu được chuyển khoản');

-- ----- UC04: thiết bị, kỹ thuật viên, lịch bảo trì, công việc (seed/uc04.sql) -----
INSERT IGNORE INTO equipment (id, name, location, status, installed_at, note) VALUES
(1, 'Thang máy A1', 'Tòa A - Sảnh chính', 'ACTIVE', '2024-03-15', 'Thang máy khách 1000kg'),
(2, 'Máy bơm nước tăng áp B2', 'Tầng hầm B2 - Phòng kỹ thuật', 'MAINTENANCE', '2023-11-10', 'Kiểm tra định kỳ van áp suất'),
(3, 'Máy phát điện dự phòng 500kVA', 'Tầng hầm B1 - Khu kỹ thuật', 'ACTIVE', '2024-01-20', 'Chạy thử tải hàng tháng'),
(4, 'Hệ thống camera sảnh B', 'Tòa B - Tầng 1', 'BROKEN', '2023-08-05', 'Mất tín hiệu đầu ghi kênh 4');

INSERT IGNORE INTO technicians (id, full_name, specialty, phone, status, user_id) VALUES
(1, 'Phạm Văn Kỹ Thuật', 'Điện - Thang máy', '0912345678', 'ACTIVE',
    (SELECT id FROM users WHERE username = 'kythuat' LIMIT 1)),
(2, 'Nguyễn Minh Tuấn', 'Cấp thoát nước - HVAC', '0987654321', 'ACTIVE', NULL);

INSERT IGNORE INTO maintenance_schedules (id, equipment_id, planned_date, frequency, note, status) VALUES
(1, 1, '2026-12-05', 'MONTHLY', 'Bảo trì định kỳ cáp tải và phanh thang máy A1', 'PLANNED'),
(2, 2, '2026-11-28', 'QUARTERLY', 'Thay phớt và kiểm tra động cơ máy bơm B2', 'PLANNED'),
(3, 3, '2026-11-15', 'MONTHLY', 'Kiểm tra dầu máy và ắc quy khởi động', 'DONE');

INSERT IGNORE INTO maintenance_tasks (
    id, equipment_id, schedule_id, technician_id, title, description,
    priority, start_date, end_date, status, result
) VALUES
(1, 2, 2, 1, 'Bảo trì máy bơm tăng áp B2', 'Kiểm tra rò rỉ phớt bơm và đo dòng tải động cơ',
    'HIGH', '2026-11-28', NULL, 'IN_PROGRESS', NULL),
(2, 4, NULL, 1, 'Sửa đầu ghi camera sảnh B', 'Kiểm tra nguồn cấp và dây tín hiệu kênh 4',
    'URGENT', '2026-11-29', NULL, 'PENDING', NULL),
(3, 3, 3, 2, 'Kiểm tra máy phát điện tháng 11', 'Chạy không tải 15 phút, kiểm tra mức nhiên liệu',
    'MEDIUM', '2026-11-15', '2026-11-15', 'DONE', 'Hoạt động ổn định');

-- ----- UC03: seed phản ánh demo (seed/uc03.sql) ------------------------------
INSERT IGNORE INTO feedbacks
    (id, household_id, resident_id, category, priority, content, status,
     response, responded_by, responded_at, merged_into_id, attachment_url, created_at)
VALUES
(1, 1, 1, 'ELEVATOR', 'HIGH',
    'Thang máy tòa A tầng 6 kêu to và rung khi di chuyển, đề nghị kiểm tra sớm.',
    'NEW', NULL, NULL, NULL, NULL, NULL, '2026-12-07 08:15:00'),
(2, 3, 6, 'WATER', 'MEDIUM',
    'Vòi nước tầng 15 yếu vào buổi tối, nước đục khoảng 10 phút đầu.',
    'IN_PROGRESS',
    'Ban quản lý đã ghi nhận và chuyển bộ phận kỹ thuật kiểm tra máy bơm tăng áp.',
    (SELECT id FROM users WHERE username = 'quanly' LIMIT 1), '2026-12-05 14:30:00', NULL, NULL,
    '2026-12-04 19:40:00'),
(3, 6, 10, 'CLEANING', 'LOW',
    'Hành lang tầng 12 chưa được lau dọn trong hai ngày.',
    'RESOLVED',
    'Đã nhắc nhở tổ vệ sinh; hành lang đã được dọn sạch ngày 02/12.',
    (SELECT id FROM users WHERE username = 'quanly' LIMIT 1), '2026-12-02 10:05:00', NULL, NULL,
    '2026-12-01 07:50:00');

-- ----- UC05: seed gửi xe demo (seed/uc05.sql) --------------------------------
INSERT IGNORE INTO vehicles (id, household_id, vehicle_type, license_plate, brand, monthly_fee, registered_date, status, note) VALUES
(1, 1, 'MOTORBIKE', '29E1-123.45', 'Honda Vision', 70000.00, '2024-01-10', 'ACTIVE', 'Gửi hầm B1'),
(2, 2, 'CAR', '30A-678.90', 'Toyota Vios', 1200000.00, '2024-03-01', 'ACTIVE', 'Gửi hầm B2');

INSERT IGNORE INTO parking_cards (id, vehicle_id, card_code, status, issued_date, locked_reason, replaced_by_id, note) VALUES
(1, 1, 'PC-00001', 'ACTIVE', '2024-01-10', NULL, NULL, 'Thẻ xe máy hầm B1'),
(2, 2, 'PC-00002', 'ACTIVE', '2024-03-01', NULL, NULL, 'Thẻ ô tô hầm B2');

INSERT IGNORE INTO vehicle_registrations
    (id, household_id, vehicle_id, license_plate, vehicle_type, brand, owner_name,
     status, reject_reason, requested_by, processed_by, processed_at, created_at)
VALUES
(1, 1, 1, '29E1-123.45', 'MOTORBIKE', 'Honda Vision', 'Phạm Văn Thái',
    'APPROVED', NULL,
    (SELECT id FROM users WHERE username = 'cudan' LIMIT 1),
    (SELECT id FROM users WHERE username = 'quanly' LIMIT 1), '2024-01-10 09:30:00', '2024-01-09 20:10:00'),
(2, 5, NULL, '29B1-555.66', 'MOTORBIKE', 'Yamaha Exciter', 'Nguyễn Minh An',
    'PENDING', NULL,
    (SELECT id FROM users WHERE username = 'quanly' LIMIT 1), NULL, NULL, '2026-12-08 16:45:00');

