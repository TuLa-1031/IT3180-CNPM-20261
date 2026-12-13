# Kịch bản demo BlueMoon (5 luồng)

Mục tiêu: 10–12 phút, chạy trên dữ liệu thật (MySQL), không dùng dữ liệu mẫu trong trình duyệt.

## 0. Chuẩn bị (làm trước 10 phút)

```bash
# 1) Database sạch — chỉ một file, nhớ cờ utf8mb4
mysql --default-character-set=utf8mb4 -u root -p < database/init_database.sql

# 2) Backend (cần JDK 21, MySQL đang chạy)
mvn -f backend/pom.xml spring-boot:run
curl -s http://localhost:8080/api/health      # {"status":"UP","dbConnected":true}

# 3) Frontend
cd frontend && npm install && npm run dev     # http://localhost:5173
```

Tài khoản demo (mật khẩu `123456`): `admin` (ADMIN), `quanly` (MANAGER), `ketoan` (ACCOUNTANT),
`kythuat` (TECHNICIAN), `cudan` (RESIDENT — hộ `BM-0601`).

Dữ liệu có sẵn: 8 hộ, 13 nhân khẩu, 6 khoản thu, 7 phiếu thu, 10 giao dịch, 3 phản ánh,
2 xe + 2 đăng ký + 2 thẻ gửi xe, 4 thiết bị + 3 lịch + 3 việc bảo trì.

## 1. Hộ gia đình, nhân khẩu, biến động — `quanly` (~2 phút)

1. Đăng nhập `quanly` → **Hộ gia đình** → **Thêm hộ**: mã `BM-DEMO`, căn hộ `DEMO`, tầng 9, diện tích 68, chủ hộ "Nguyễn Demo".
2. Mở hộ vừa tạo → **Thêm nhân khẩu** (chủ hộ).
3. Sang **Biến động** → tạo `MOVE_OUT` cho một nhân khẩu của hộ `BM-0601`.
   Kỳ vọng: nhân khẩu `MOVED_OUT`, **hộ vẫn `ACTIVE`** vì còn người ở.
4. Tạo `MOVE_IN` để khôi phục; (tuỳ chọn) tạo `MOVE_OUT` cho hộ chỉ có 1 nhân khẩu → hộ `MOVED_OUT`.

Điểm nhấn: quy tắc "chỉ hộ không còn nhân khẩu mới chuyển đi" (issue #14 trước đây đã sửa).

## 2. Thu phí, công nợ — `ketoan` (+ `cudan`) (~2,5 phút)

1. `ketoan` → **Khoản thu** → **Thêm khoản thu** (ví dụ phí dịch vụ tháng 12, tính theo m²).
2. **Sinh hóa đơn** cho khoản thu → xem danh sách phiếu thu.
3. **Thu phí** → chọn phiếu → ghi nhận nộp **một phần** → mở chi tiết phiếu → **duyệt giao dịch**.
4. Sang cổng cư dân `cudan` → **Hóa đơn** → thấy phiếu `PARTIAL`, bấm **Nộp tiền** cho phần còn thiếu,
   xem **Lịch sử** (có mã giao dịch `GD-yyyyMM-id`).
5. `ketoan` duyệt giao dịch vừa nộp → công nợ cập nhật.

Điểm nhấn: duyệt lại cùng giao dịch trả `409 TRANSACTION_ALREADY_APPROVED` (không cộng trùng);
cư dân chỉ thấy phiếu của hộ mình (hộ khác trả `404`).

## 3. Phản ánh — `cudan` rồi `quanly` (~2 phút)

1. `cudan` → **Phản ánh** → gửi phản ánh (loại Thang máy, ưu tiên Cao). Không cần chọn hộ: server lấy từ tài khoản.
2. `quanly` → **Phản ánh** → mở phản ánh → **Nhận xử lý** → **Phản hồi** → **Hoàn tất**.
3. Quay lại `cudan` → **Phản ánh** → thấy trạng thái và nội dung trả lời.
4. (Tuỳ chọn) `quanly` → **Phản ánh** → **Thống kê** → chọn quý → bảng theo trạng thái; thử gộp 2 phản ánh.

Điểm nhấn: cư dân xem phản ánh của người khác bị `404`; đổi trạng thái sai luồng trả `409 FEEDBACK_INVALID_STATE`.

## 4. Bảo trì — `quanly` + `kythuat` (~2 phút)

1. `quanly` → **Thiết bị** → thêm thiết bị; **Lịch bảo trì** → thêm lịch.
2. **Công việc** → tạo việc → **Giao việc** cho kỹ thuật viên.
3. `kythuat` → **Việc của tôi** → **Bắt đầu** → **Hoàn thành** (nhập kết quả).
4. `quanly` → **Công việc** → **Nghiệm thu** → mở **Lịch sử bảo trì** thấy người nghiệm thu, ngày xong.

Điểm nhấn: nghiệm thu lại trả `409 TASK_ALREADY_ACCEPTED`; kỹ thuật chỉ thấy việc của mình.

## 5. Đăng ký gửi xe, thẻ — `cudan` rồi `quanly` (~2 phút)

1. `cudan` → **Gửi xe** → nhập biển số, loại xe, chủ xe → **Gửi yêu cầu** (không chọn hộ).
2. `quanly` → **Đăng ký gửi xe** → **Duyệt** yêu cầu → hệ thống tạo xe + thẻ `PC-xxxxx`.
3. Sang **Thẻ gửi xe** → **Khóa** thẻ (kèm lý do) → **Cấp lại** thẻ; thẻ cũ thành `REPLACED`.
4. `cudan` → **Gửi xe** → thấy trạng thái yêu cầu và thẻ của hộ mình.
5. (Tuỳ chọn) `quanly` → **Phương tiện** → thêm xe, đổi trạng thái `Ngừng/Kích hoạt`.

Điểm nhấn: duyệt lại yêu cầu trả `409 REGISTRATION_NOT_PENDING`; từ chối thiếu lý do `400`;
cư dân tự duyệt/khóa thẻ bị `403`.

## Phương án dự phòng khi mạng/UI lỗi

Dùng Postman với các collection có sẵn (đặt biến `baseUrl`, `password`, `residentPass`):

| File | Nội dung |
|---|---|
| `tests/postman/uc00.json` | Đăng nhập, thông báo, thống kê |
| `tests/postman/uc01.json` | Hộ, nhân khẩu, biến động |
| `tests/postman/uc02.json` | Khoản thu, thu phí, duyệt giao dịch, biệt lệ cư dân |
| `tests/postman/uc03.json` | Phản ánh, gộp, thống kê quý, kịch bản cư dân |
| `tests/postman/uc04.json` | Thiết bị, lịch, công việc, nghiệm thu |
| `tests/postman/uc05.json` | Đăng ký xe, thẻ, CRUD xe, kịch bản cư dân |

## Câu hỏi có thể bị hỏi

- **Phân quyền ở đâu?** Backend (`SecurityConfig` + `@PreAuthorize` + kiểm sở hữu trong service);
  frontend chỉ ẩn/hiện menu.
- **Cư dân có sửa được dữ liệu hộ khác không?** Không: hộ lấy từ token (`ResidentScope`), hộ khác trả `404`.
- **Dữ liệu demo ở đâu?** `database/init_database.sql` (17 bảng + seed UC01–UC05), chạy lại không lỗi.
- **Kiểm thử tự động?** `mvn test` 100 test backend + 6 bộ Postman; frontend kiểm bằng build + chạy thật.
