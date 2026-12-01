-- ============================================================================
-- UC02: payment transactions (lịch sử giao dịch thanh toán)
-- Date: 2026-12-01
-- Run after database/init_database.sql and 20261127-uc04-maintenance.sql:
--   mysql --default-character-set=utf8mb4 -u root -p bluemoon_db < database/migrations/20261201-uc02-payment-transactions.sql
--
-- Thay đổi:
--   1. Tạo bảng payment_transactions: mỗi lần nộp tiền là một dòng chờ duyệt
--   2. Chỉ mục (payment_id, status) phục vụ danh sách giao dịch theo phiếu thu
--   3. Không sửa payments: amount_paid, status của phiếu thu do service cập nhật khi duyệt
-- ============================================================================

USE bluemoon_db;

CREATE TABLE IF NOT EXISTS payment_transactions (
    id INT AUTO_INCREMENT PRIMARY KEY,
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
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;