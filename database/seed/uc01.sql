-- ============================================================================
-- UC01: Sample households, residents, and residence changes for demo.
-- Safe to re-run after database/init_database.sql (explicit IDs + INSERT IGNORE).
-- ============================================================================

USE bluemoon_db;

INSERT IGNORE INTO households (
    id, household_code, apartment_number, floor, area, owner_name, phone, move_in_date, status
) VALUES
(1, 'BM-0601', '601', 6, 75.50, 'Phạm Văn Thái', '0981112233', '2023-05-10', 'ACTIVE'),
(2, 'BM-1002', '1002', 10, 92.00, 'Hồ Tú Toàn', '0982223344', '2023-06-15', 'ACTIVE'),
(3, 'BM-1504', '1504', 15, 110.00, 'Vũ Kim Thu', '0983334455', '2024-01-20', 'ACTIVE'),
(4, 'BM-K101', 'Kiot 01', 1, 60.00, 'Ngô Quang Minh', '0984445566', '2023-04-01', 'ACTIVE'),
(5, 'BM-0803', '803', 8, 82.00, 'Nguyễn Minh An', '0985556677', '2024-02-12', 'ACTIVE'),
(6, 'BM-1201', '1201', 12, 95.50, 'Trần Thu Trang', '0986667788', '2024-03-08', 'ACTIVE'),
(7, 'BM-1802', '1802', 18, 88.00, 'Đặng Quốc Bảo', '0987778899', '2024-05-20', 'ACTIVE'),
(8, 'BM-2006', '2006', 20, 105.00, 'Lưu Thanh Hà', '0988889900', '2024-08-01', 'ACTIVE');

INSERT IGNORE INTO residents (
    id, household_id, full_name, date_of_birth, gender, identity_card,
    relationship_to_owner, occupation, hometown, residence_status
) VALUES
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

INSERT IGNORE INTO residence_changes (
    id, resident_id, household_id, change_type, start_date, end_date,
    destination_or_origin, reason, created_by
) VALUES
(1, 5, 2, 'TEMPORARY_ABSENCE', '2026-10-01', '2026-12-31', 'TP. Hồ Chí Minh', 'Đi công tác dài hạn', 1),
(2, 7, 4, 'TEMPORARY_RESIDENCE', '2026-09-15', '2027-09-15', 'Thanh Xuân, Hà Nội', 'Thuê kiot kinh doanh và sinh sống', 1),
(3, 9, 5, 'TEMPORARY_RESIDENCE', '2026-11-01', '2027-10-31', 'Căn hộ BM-0803', 'Đăng ký tạm trú cùng gia đình', 1);
