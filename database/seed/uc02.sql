-- ============================================================================
-- UC02: seed dữ liệu demo thu phí, công nợ và biên lai (G4-A1)
-- Date: 2026-12-10
-- Chạy sau init_database.sql và toàn bộ database/migrations/*.sql:
--   mysql --default-character-set=utf8mb4 -u root -p bluemoon_db < database/seed/uc02.sql
--
-- Nội dung:
--   1. Thêm 2 khoản thu (id 5-6) để đủ 6 khoản thu demo
--   2. Thêm phiếu thu cho hộ 1 (UNPAID + PARTIAL) và hộ 2 (UNPAID)
--   3. 10 giao dịch PENDING/APPROVED/REJECTED kèm transaction_code
-- Dùng INSERT IGNORE + id cố định nên chạy lại không tạo bản ghi trùng.
-- ============================================================================

USE bluemoon_db;

-- ----- 1. Khoản thu bổ sung -------------------------------------------------
INSERT IGNORE INTO fees (id, fee_code, name, fee_type, is_mandatory, calculation_method, unit_price,
                         billing_month, billing_year, start_date, due_date, description, status, created_by) VALUES
(5, 'GUI-XE-2026-12', 'Phí gửi xe tháng 12/2026', 'PARKING', TRUE, 'BY_VEHICLE', 70000.00, 12, 2026,
 '2026-12-01', '2026-12-31', 'Phí gửi xe máy tháng 12/2026', 'OPEN', 1),
(6, 'DV-2026-12', 'Phí dịch vụ chung cư tháng 12/2026', 'SERVICE', TRUE, 'PER_AREA', 5000.00, 12, 2026,
 '2026-12-01', '2026-12-31', 'Phí vệ sinh, cảnh quan và an ninh tháng 12/2026', 'OPEN', 1);

-- ----- 2. Phiếu thu: hộ 1 có UNPAID + PARTIAL để cư dân nộp tiền được --------
INSERT IGNORE INTO payments (id, household_id, fee_id, amount_due, amount_paid, payment_date,
                             payment_method, status, collected_by, note) VALUES
(5, 1, 5, 70000.00, 0.00, NULL, 'CASH', 'UNPAID', NULL, 'Phí gửi xe tháng 12/2026'),
(6, 1, 6, 377500.00, 100000.00, '2026-12-05 10:00:00', 'BANK_TRANSFER', 'PARTIAL', 2,
 'Cư dân nộp một phần phí dịch vụ'),
(7, 2, 6, 460000.00, 0.00, NULL, 'CASH', 'UNPAID', NULL, 'Hộ 2 chưa nộp phí dịch vụ tháng 12/2026');

-- ----- 3. Lịch sử giao dịch (10 dòng) ---------------------------------------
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
