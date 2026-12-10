-- ============================================================================
-- UC02: mã giao dịch cho payment_transactions (G3-A1)
-- Date: 2026-12-10
-- Run after database/migrations/20261201-uc02-payment-transactions.sql:
--   mysql --default-character-set=utf8mb4 -u root -p bluemoon_db < database/migrations/20261210-uc02-transaction-code.sql
--
-- Thay đổi:
--   1. Thêm cột transaction_code + khóa duy nhất để tra cứu biên lai
--   2. Điền mã cho giao dịch đã có: GD-<yyyyMM>-<id> (cùng định dạng service sinh)
-- ============================================================================

USE bluemoon_db;

ALTER TABLE payment_transactions
    ADD COLUMN transaction_code VARCHAR(30) NULL AFTER id,
    ADD UNIQUE KEY uq_payment_transactions_code (transaction_code);

UPDATE payment_transactions
SET transaction_code = CONCAT('GD-', DATE_FORMAT(paid_at, '%Y%m'), '-', id)
WHERE transaction_code IS NULL;
