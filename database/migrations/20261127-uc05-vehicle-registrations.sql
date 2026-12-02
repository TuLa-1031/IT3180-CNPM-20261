-- ============================================================================
-- UC05: Đăng ký gửi xe và thẻ xe (vehicle_registrations, parking_cards)
-- Date: 2026-11-28 | Task: G1-D4 | Người làm: Đức
-- Chạy sau init_database.sql (cần households, vehicles, users).
-- vehicle_type khớp vehicles.vehicle_type (MOTORBIKE, CAR).
-- ============================================================================

USE bluemoon_db;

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
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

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
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;
