-- ============================================================================
-- UC03: Bảng phản ánh (feedbacks)
-- Date: 2026-11-27 | Task: G1-D1 | Người làm: Đức
-- Chạy sau database/init_database.sql (cần households, residents, users).
-- category = FeedbackCategory, priority = Priority (enums/ của Lâm).
-- ============================================================================

USE bluemoon_db;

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
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;
