-- ============================================================================
-- UC05: Dữ liệu mẫu gửi xe (2 xe, 2 đăng ký, 2 thẻ)
-- Chạy lại nhiều lần không lỗi (INSERT IGNORE + id cố định).
-- Cần có sẵn: households 1, 2, 5; users 'quanly' (xem init_database.sql).
-- Đăng ký số 1 (đã duyệt) thuộc hộ của tài khoản 'cudan'; đăng ký số 2 đang chờ để demo bấm Duyệt.
-- Mã thẻ theo mẫu PC-%05d của hệ thống, thẻ mới phát sinh sẽ bắt đầu từ PC-00003.
-- ============================================================================

USE bluemoon_db;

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
