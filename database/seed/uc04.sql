-- ============================================================================
-- UC04: Sample seed data for equipment, technicians, schedules, and tasks
-- Safe to re-run (uses explicit IDs + INSERT IGNORE).
-- ============================================================================

USE bluemoon_db;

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
