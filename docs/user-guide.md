# Hướng dẫn sử dụng BlueMoon

BlueMoon là phần mềm quản lý chung cư: hộ khẩu/nhân khẩu, thu phí – công nợ, phản ánh,
bảo trì và gửi xe. Có hai giao diện: **cổng nhân viên** (Ban quản lý, kế toán, kỹ thuật)
và **cổng cư dân**.

## 1. Đăng nhập

Mở `http://localhost:5173`, đăng nhập bằng tài khoản được cấp. Tài khoản demo (mật khẩu `123456`):

| Tài khoản | Vai trò | Giao diện |
|---|---|---|
| `admin` | ADMIN | Nhân viên (toàn quyền) |
| `quanly` | MANAGER | Nhân viên |
| `ketoan` | ACCOUNTANT | Nhân viên |
| `kythuat` | TECHNICIAN | Nhân viên |
| `cudan` | RESIDENT | Cổng cư dân |

Sau khi đăng nhập, menu bên trái chỉ hiện những mục vai trò được phép dùng.
Phiên đăng nhập hết hạn sau 8 giờ hoặc khi bấm **Đăng xuất**.

## 2. Cổng cư dân

- **Trang chủ**: các thẻ tóm tắt hóa đơn sắp đến hạn, phản ánh đang xử lý, đăng ký xe, thông báo.
- **Hộ của tôi**: thông tin hộ, hồ sơ của bạn và **danh sách thành viên trong hộ** (chỉ đọc).
- **Hóa đơn**: phiếu thu của hộ, số còn thiếu; bấm **Nộp tiền** để gửi yêu cầu thanh toán
  (chờ kế toán duyệt); **Lịch sử** xem các lần nộp kèm **mã giao dịch** và bấm **Xem biên lai**.
- **Phản ánh**: gửi phản ánh (loại, ưu tiên, nội dung) và theo dõi trạng thái, nội dung trả lời.
  Không cần chọn hộ — hệ thống tự lấy từ tài khoản của bạn.
- **Gửi xe**: gửi yêu cầu đăng ký xe, xem trạng thái yêu cầu và thẻ gửi xe của hộ.
- **Thông báo**: hộp thư trong ứng dụng; đánh dấu đã đọc từng thông báo hoặc tất cả.
- **Tài khoản** (chân sidebar): xem thông tin cá nhân (chỉ đọc — liên hệ Ban quản trị để sửa)
  và đổi mật khẩu.

## 3. Cổng nhân viên

### Ban quản lý / Admin

- **Bảng điều khiển, Thống kê**: số hộ, thu trong tháng, nợ, phản ánh mới, biểu đồ doanh thu/công nợ.
- **Hộ gia đình**: thêm/sửa/xóa hộ, xem nhân khẩu của hộ; **Nhân khẩu**: thêm/sửa/xóa;
  **Biến động**: ghi tạm trú, tạm vắng, chuyển đến/đi. Hộ đã chuyển đi không nhận hóa đơn mới.
- **Khoản thu, Thu phí**: tạo khoản thu, sinh hóa đơn, ghi nhận nộp, duyệt/từ chối giao dịch;
  **Thu hộ**: hóa đơn điện/nước/internet.
- **Phản ánh**: nhận xử lý, trả lời, từ chối/hoàn tất, gộp phản ánh trùng, xem **Thống kê** theo quý.
- **Thiết bị, Lịch bảo trì, Công việc**: tạo thiết bị/lịch, tạo việc, giao kỹ thuật viên, nghiệm thu;
  **Lịch sử bảo trì** để tra cứu.
- **Phương tiện, Đăng ký gửi xe, Thẻ gửi xe**: quản lý xe, duyệt/từ chối yêu cầu (bắt buộc lý do khi từ chối),
  khóa/cấp lại thẻ.
 - **Người dùng** (nhóm Hệ thống, chỉ ADMIN): thêm/sửa tài khoản, khóa/mở, gán tài khoản cư dân với nhân khẩu.
 - **Thông báo, Tài khoản**: hộp thư và đổi mật khẩu.

### Kế toán

- Quản lý **Khoản thu**, **Thu phí**, **Thu hộ** và **duyệt giao dịch thanh toán** (chỉ kế toán duyệt tiền).
- Đọc được phương tiện, hộ/nhân khẩu, thống kê; không vào phản ánh/bảo trì.

### Kỹ thuật viên

- **Việc của tôi**: xem việc được giao, bấm **Bắt đầu** / **Hoàn thành** (nhập kết quả).
- Đọc **Thiết bị**, **Lịch bảo trì**, **Công việc**, **Phản ánh** (chỉ đọc); không thấy dữ liệu tài chính.

## 4. Quy tắc và lỗi thường gặp

- **Quyền**: kiểm ở backend. Cư dân chỉ thao tác trên dữ liệu hộ mình; truy cập hộ khác trả `404`
  (không lộ sự tồn tại), thiếu quyền trả `403`.
- **Dữ liệu nhập**: biển số được chuẩn hóa (bỏ khoảng trắng, viết hoa); mã hộ/khoản thu/biển số không được trùng
  (`409 DUPLICATE_CODE`).
- **Luồng trạng thái**: phản ánh `NEW → IN_PROGRESS → RESOLVED/REJECTED`; công việc `PENDING → IN_PROGRESS → DONE`;
  yêu cầu gửi xe `PENDING → APPROVED/REJECTED`; thẻ `ACTIVE → LOCKED`, cấp lại thì thẻ cũ `REPLACED`.
- **Thanh toán**: giao dịch `PENDING` chờ kế toán duyệt; duyệt lại trả `409`; nộp vượt dư nợ trả `409 PAYMENT_OVERPAY`.
- **Tiếng Việt bị lỗi font khi nạp DB**: thêm `--default-character-set=utf8mb4` khi chạy `mysql`.

## 5. Câu hỏi thường gặp

- **Quên mật khẩu?** Liên hệ Admin; Admin có thể khóa/mở tài khoản trong mục Người dùng.
- **Cư dân muốn sửa họ tên/email?** Trang Tài khoản là chỉ đọc; Ban quản trị cập nhật.
- **Không thấy menu nào?** Menu lọc theo vai trò; tài khoản chưa gắn nhân khẩu sẽ không dùng được cổng cư dân.
- **Dữ liệu demo bị rối sau khi thử?** Chạy lại `database/init_database.sql` (an toàn, không tạo bản ghi trùng).
