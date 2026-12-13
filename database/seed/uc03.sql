-- ============================================================================
-- UC03: Dữ liệu mẫu phản ánh của cư dân (3 phản ánh: NEW, IN_PROGRESS, RESOLVED)
-- Chạy lại nhiều lần không lỗi (INSERT IGNORE + id cố định).
-- Cần có sẵn: households 1, 3, 6; residents 1, 6, 10; users 'quanly' (xem init_database.sql).
-- Phản ánh số 1 thuộc tài khoản demo 'cudan' (resident 1) để thử trang MyFeedbacks.
-- ============================================================================

USE bluemoon_db;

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
