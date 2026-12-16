# Sơ đồ kiến trúc phân cấp chức năng & biểu đồ gói UML — BlueMoon

| Thuộc tính | Giá trị |
|---|---|
| **Sản phẩm** | 2 sơ đồ thiết kế + tài liệu mô tả |
| **Nguồn đối chiếu** | `docs/kien-truc-he-thong.md` §2–§7, `docs/quy-uoc-code.md` §1, mã nguồn `backend/`, `frontend/src/`, `database/init_database.sql` |
| **Công cụ vẽ** | PlantUML 1.2024.8 (`@startwbs`, `@startuml`) |
| **Tệp nguồn** | [`function-hierarchy.puml`](function-hierarchy.puml), [`package-diagram.puml`](package-diagram.puml) |
| **Tệp kết xuất** | `function-hierarchy.png` / `.svg`, `package-diagram.png` / `.svg` |

> **Cách đọc nhanh:** sơ đồ 1 trả lời “hệ thống làm được những gì, chia thành bao nhiêu nhóm”;
> sơ đồ 2 trả lời “mã nguồn chia gói thế nào, gói nào được phép phụ thuộc gói nào”.

---

## 1. Sơ đồ 1 — Kiến trúc phân cấp chức năng

### 1.1 Hình vẽ

![Sơ đồ phân cấp chức năng BlueMoon](function-hierarchy.png)

Sơ đồ có **3 cấp**:

| Cấp | Nội dung | Số lượng |
|---|---|---|
| 0 | Hệ thống Quản lý Chung cư BlueMoon | 1 |
| 1 | Nhóm chức năng (5 nghiệp vụ + 3 nhóm dùng chung) | 8 |
| 2 | Chức năng chi tiết (mã `x.y`) | 42 |

Mỗi thẻ cấp 2 ghi: **mã chức năng · tên chức năng**, dòng dưới là **tác nhân** và **thao tác/quy tắc chính**.
Tác nhân viết tắt: `ADM` Quản trị, `BQL` Ban quản lý, `KT` Kế toán, `KTV` Đơn vị kỹ thuật, `CD` Cư dân, `HT` Hệ thống tự động.

### 1.2 Tổng quan 8 nhóm

| Mã | Nhóm | Tác nhân chính | Mục đích | Chức năng con | Dữ liệu/API neo |
|---|---|---|---|---|---|
| G1 | Xác thực & tài khoản | Tất cả, ADM | Xác định danh tính, cấp JWT, quản lý phiên và tài khoản | 1.1–1.5 | `users`, `/api/auth/*`, `/api/users` |
| UC01 | Cư dân & căn hộ | BQL, ADM, CD | Một nguồn dữ liệu duy nhất cho hộ, nhân khẩu, biến động | 2.1–2.4 | `households`, `residents`, `residence_changes` |
| UC02 | Thu phí & công nợ | KT, BQL, CD | Quản lý khoản thu, sinh hóa đơn, thu tiền, duyệt giao dịch, công nợ | 3.1–3.7 | `fees`, `payments`, `payment_transactions`, `utility_bills` |
| UC03 | Phản ánh & dịch vụ | CD, BQL, KTV | Tiếp nhận – xử lý – phản hồi – gộp – thống kê phản ánh | 4.1–4.6 | `feedbacks` |
| UC04 | Bảo trì & vận hành | BQL, KTV | Thiết bị, lịch bảo trì, công việc, phân công, nghiệm thu | 5.1–5.6 | `equipment`, `maintenance_schedules`, `maintenance_tasks`, `technicians` |
| UC05 | Gửi xe & thẻ xe | CD, BQL | Yêu cầu gửi xe, duyệt, cấp/khóa/cấp lại thẻ | 6.1–6.6 | `vehicles`, `vehicle_registrations`, `parking_cards` |
| G7 | Thông báo | Tất cả | Hộp thư trong ứng dụng, đánh dấu đã đọc, sinh thông báo theo sự kiện | 7.1–7.3 | `notifications` |
| G8 | Báo cáo & thống kê | BQL, KT, ADM | Số liệu tổng hợp phục vụ vận hành | 8.1–8.6 | `/api/stats/*`, đọc chéo 8 bảng |

### 1.3 Mô tả chi tiết 42 chức năng

Ký hiệu: **API** là endpoint chính; **màn hình** là route trong `frontend/src` (Admin Portal nếu không ghi
`/resident`). Cột “Xử lý” tóm tắt quy tắc đã cài trong service.

#### G1 — Xác thực & tài khoản

| Mã | Chức năng | Tác nhân | Đầu vào → đầu ra | Xử lý chính | API · màn hình |
|---|---|---|---|---|---|
| 1.1 | Đăng nhập & cấp JWT | Tất cả | `username`, `password` → `{ token, user }` | Tìm tài khoản, so khớp BCrypt, kiểm tra `ACTIVE`, ký JWT 8 giờ chứa `role`, `userId`, `residentId` | `POST /api/auth/login` · `/login` |
| 1.2 | Đăng ký cư dân | CD | `username`, `password`, `fullName`, `email`, `phone` → hồ sơ | Chặn trùng username, băm mật khẩu, luôn gán `RESIDENT`, `ACTIVE`; chưa gắn `resident_id` | `POST /api/auth/register` · `/register` |
| 1.3 | Khôi phục phiên & đăng xuất | Tất cả | Token trong `localStorage` → hồ sơ người dùng | Gọi `/auth/me`; token hỏng/hết hạn thì xóa và đưa về `/login`; đăng xuất xóa token phía client | `GET /api/auth/me` · route guard `Protected` |
| 1.4 | Đổi mật khẩu | Tất cả | Mật khẩu cũ, mới → `204` | Kiểm tra mật khẩu cũ, mật khẩu mới phải khác, băm lại BCrypt | `PUT /api/auth/password` · `/account` |
| 1.5 | Quản lý tài khoản nhân viên | ADM | Danh sách, tạo, sửa, khóa/mở tài khoản; gán tài khoản cư dân với nhân khẩu | CRUD tài khoản; `status` ACTIVE/LOCKED; `resident_id` duy nhất, chỉ gán cho RESIDENT; mật khẩu BCrypt, không trả ra API | `GET/POST /api/users`, `PUT /api/users/{id}`, `PATCH /api/users/{id}/status` · `/users` |

#### UC01 — Cư dân & căn hộ

| Mã | Chức năng | Tác nhân | Đầu vào → đầu ra | Xử lý chính | API · màn hình |
|---|---|---|---|---|---|
| 2.1 | Quản lý hộ gia đình | BQL/ADM | Thông tin hộ (mã, căn hộ, tầng, diện tích, chủ hộ, SĐT, trạng thái) → hồ sơ hộ | Mã hộ duy nhất; trạng thái `ACTIVE`/`MOVED_OUT`; không xóa hộ đã có nhân khẩu hoặc thanh toán | `/api/households` CRUD · `/households` |
| 2.2 | Quản lý nhân khẩu | BQL/ADM | Nhân khẩu + `householdId` → hồ sơ nhân khẩu | Hộ phải tồn tại; CCCD 9–12 chữ số và duy nhất; trạng thái cư trú thuộc 4 giá trị; không xóa nhân khẩu đã có biến động | `/api/residents` CRUD · `/residents` |
| 2.3 | Biến động nhân khẩu | BQL/ADM | `residentId`, `householdId`, loại biến động, ngày, lý do → bản ghi biến động | Nhân khẩu phải thuộc hộ; loại `TEMPORARY_RESIDENCE`, `TEMPORARY_ABSENCE`, `MOVE_IN`, `MOVE_OUT`; cập nhật trạng thái cư trú tương ứng | `/api/residence-changes` CRUD · `/changes` |
| 2.4 | Tra cứu hộ của tôi | CD | Token → hộ, nhân khẩu, biến động của chính mình | Suy ra `resident_id` từ token, không nhận `householdId` từ client; hộ khác trả `404` | `GET /api/households/me`, `/api/residents/me` · `/resident/household` |

#### UC02 — Thu phí & công nợ

| Mã | Chức năng | Tác nhân | Đầu vào → đầu ra | Xử lý chính | API · màn hình |
|---|---|---|---|---|---|
| 3.1 | Quản lý khoản thu | KT/ADM | Mã khoản thu, tên, cách tính, đơn giá, kỳ thu → khoản thu | Mã duy nhất; trạng thái `OPEN`/`CLOSED`; chỉ xóa khi chưa có hóa đơn, đã phát sinh thì đóng | `/api/fees` CRUD · `/fees` |
| 3.2 | Sinh hóa đơn hàng loạt | KT/ADM | `feeId` → danh sách hóa đơn mới | Quét hộ `ACTIVE`, bỏ qua hộ đã có hóa đơn của khoản thu, tính `amountDue`, trạng thái `UNPAID` | `POST /api/fees/{id}/generate` · `/fees` |
| 3.3 | Ghi nhận thanh toán | KT/CD | `paymentId`, số tiền, phương thức → giao dịch `PENDING` | Chặn nộp khi đã đủ, chặn vượt dư nợ; sinh mã biên lai `GD-yyyyMM-id`; cư dân chỉ nộp phiếu của hộ mình | `POST /api/payments/{id}/transactions` · `/payments`, `/resident/bills` |
| 3.4 | Duyệt / từ chối giao dịch | KT | `transactionId` → giao dịch `APPROVED`/`REJECTED` | Chỉ xử lý giao dịch `PENDING`; duyệt thì cộng `amountPaid`, cập nhật `PAID`/`PARTIAL`, ghi người duyệt/thời điểm | `PATCH /api/transactions/{id}/approve` hoặc `/reject` · `/payments` |
| 3.5 | Công nợ & biên lai | KT/BQL/CD | Bộ lọc → dư nợ từng khoản thu, lịch sử giao dịch | Dư nợ = `amountDue − amountPaid`; biên lai lấy từ `payment_transactions`; cư dân chỉ thấy hộ mình | `GET /api/fees/{id}/debts`, `GET /api/payments/{id}/transactions` · `/fees`, `/payments`, `/resident/bills` |
| 3.6 | Thu hộ điện, nước, internet | KT/ADM | Loại dịch vụ, chỉ số đầu/cuối, kỳ → hóa đơn thu hộ | Tính sản lượng và thành tiền; xác nhận thu tiền chuyển `PAID`; cư dân xem hóa đơn của hộ | `/api/utility-bills` CRUD, `PATCH /{id}/pay` · `/bills`, `/resident/bills` |
| 3.7 | Hóa đơn của tôi | CD | Token → danh sách hóa đơn, số đã nộp, trạng thái | Lọc theo hộ suy ra từ token; tạo giao dịch nộp tiền; không thấy dữ liệu hộ khác | `GET /api/payments`, `POST /api/payments/{id}/transactions` · `/resident/bills` |

#### UC03 — Phản ánh & dịch vụ

| Mã | Chức năng | Tác nhân | Đầu vào → đầu ra | Xử lý chính | API · màn hình |
|---|---|---|---|---|---|
| 4.1 | Gửi phản ánh | CD | Hộ, nhân khẩu, loại, ưu tiên, nội dung → phản ánh `NEW` | Hộ phải `ACTIVE`; nhân khẩu phải thuộc hộ; mặc định loại `OTHER`, ưu tiên `MEDIUM`; cư dân lấy hộ từ token | `POST /api/feedbacks` · `/resident/feedbacks` |
| 4.2 | Tiếp nhận & phân loại | BQL/ADM | Bộ lọc trạng thái/loại/ngày, trang → danh sách | Phân trang tối đa 100; chuyển trạng thái hợp lệ `NEW → IN_PROGRESS`; kỹ thuật chỉ xem | `GET /api/feedbacks`, `PATCH /api/feedbacks/{id}/status` · `/feedbacks` |
| 4.3 | Phản hồi & xử lý | BQL/ADM | Nội dung trả lời → phản ánh có `response` | Ghi `respondedBy`, `respondedAt`; chuyển `IN_PROGRESS → RESOLVED/REJECTED`; chặn phản ánh đã gộp | `POST /api/feedbacks/{id}/respond` · `/feedbacks` |
| 4.4 | Gộp phản ánh trùng | BQL/ADM | `targetId`, danh sách `ids` → phản ánh đích | Đích không nằm trong danh sách gộp; các nguồn phải tồn tại, chưa gộp; ghi `mergedIntoId` | `POST /api/feedbacks/merge` · `/feedbacks` |
| 4.5 | Thống kê phản ánh | BQL/KT | Năm, quý → số lượng theo trạng thái/loại | Đếm trên dữ liệu phản ánh, phục vụ báo cáo quý | `GET /api/stats/feedbacks` · `/statistics`, tab thống kê phản ánh |
| 4.6 | Theo dõi phản ánh của tôi | CD | Token → danh sách/chi tiết phản ánh của mình | Lọc theo `residentId` trong token; phản ánh người khác trả `404` | `GET /api/feedbacks` · `/resident/feedbacks` |

#### UC04 — Bảo trì & vận hành

| Mã | Chức năng | Tác nhân | Đầu vào → đầu ra | Xử lý chính | API · màn hình |
|---|---|---|---|---|---|
| 5.1 | Quản lý thiết bị | BQL/ADM | Tên, vị trí, ngày lắp, trạng thái → thiết bị | `ACTIVE`/`BROKEN`/`MAINTENANCE`; không xóa thiết bị còn lịch hoặc công việc | `/api/equipment` CRUD · `/equipment` |
| 5.2 | Lịch bảo trì định kỳ | BQL/ADM | `equipmentId`, ngày kế hoạch, tần suất → lịch | Tần suất `MONTHLY`/`QUARTERLY`/`HALF_YEARLY`/`YEARLY`; trạng thái `PLANNED`/`DONE`/`CANCELLED` | `/api/maintenance-schedules` CRUD · `/maintenance-schedules` |
| 5.3 | Công việc bảo trì | BQL/KTV | Thiết bị, lịch, kỹ thuật viên, tiêu đề, ưu tiên → công việc | Chỉ giao việc cho KTV `ACTIVE`, không giao việc đã `DONE`/`CANCELLED`; trạng thái `PENDING → IN_PROGRESS → DONE` (hoặc `CANCELLED`); nghiệm thu chỉ khi `DONE` và một lần | `/api/maintenance-tasks` CRUD, `/assign`, `/status`, `/accept` · `/maintenance-tasks` |
| 5.4 | Quản lý kỹ thuật viên | BQL/ADM | Hồ sơ, chuyên môn, `userId` → kỹ thuật viên | `user_id` duy nhất; trạng thái `ACTIVE`/`INACTIVE`; KTV `INACTIVE` không nhận việc | `/api/technicians` · `/maintenance-tasks` (chọn KTV) |
| 5.5 | Lịch sử bảo trì | BQL/KTV | Bộ lọc thiết bị/trạng thái → việc đã xong | Tra cứu công việc `DONE`, kết quả, người nghiệm thu | `GET /api/maintenance-tasks` · `/maintenance-history` |
| 5.6 | Việc của tôi | KTV | Token → việc được giao | Chỉ thấy việc có `technician_id` của mình; cập nhật `IN_PROGRESS`/`DONE`, ghi kết quả; không được hủy việc | `GET /api/maintenance-tasks/my`, `PATCH /{id}/status` · `/my-tasks` |

#### UC05 — Gửi xe & thẻ xe

| Mã | Chức năng | Tác nhân | Đầu vào → đầu ra | Xử lý chính | API · màn hình |
|---|---|---|---|---|---|
| 6.1 | Quản lý phương tiện | BQL/ADM | Biển số, loại xe, hãng, hộ, phí tháng → phương tiện | Biển số duy nhất; trạng thái `ACTIVE`/`INACTIVE`; không xóa xe còn thẻ | `/api/vehicles` CRUD · `/vehicles` |
| 6.2 | Đăng ký gửi xe | CD | Hộ, biển số, loại xe, chủ sở hữu → yêu cầu `PENDING` | Hộ `ACTIVE`; chặn biển số đang chờ duyệt hoặc đã thuộc hộ khác | `POST /api/vehicle-registrations` · `/resident/vehicles` |
| 6.3 | Duyệt / từ chối đăng ký | BQL/ADM | `registrationId` → yêu cầu `APPROVED`/`REJECTED` | Chỉ xử lý `PENDING`; duyệt tạo xe nếu chưa có, cấp thẻ `ACTIVE` nếu chưa có, tất cả trong một transaction; từ chối bắt buộc lý do | `PATCH /api/vehicle-registrations/{id}/approve` hoặc `/reject` · `/vehicles/registrations` |
| 6.4 | Cấp & quản lý thẻ | BQL/ADM | `vehicleId`, mã thẻ → thẻ | Sinh mã thẻ; trạng thái `ACTIVE`/`LOCKED`/`REPLACED`; ngày cấp | `/api/parking-cards` · `/vehicles/cards` |
| 6.5 | Khóa & cấp lại thẻ | BQL/ADM | `cardId`, lý do → thẻ `LOCKED` hoặc thẻ mới | Khóa thẻ đang `ACTIVE`; cấp lại đánh dấu thẻ cũ `REPLACED`, tạo thẻ mới | `PATCH /api/parking-cards/{id}/lock` hoặc `/reissue` · `/vehicles/cards` |
| 6.6 | Đăng ký & thẻ của tôi | CD | Token → yêu cầu và thẻ của hộ mình | Lọc theo hộ từ token; chỉ xem, không sửa trạng thái | `GET /api/vehicle-registrations`, `GET /api/parking-cards` · `/resident/vehicles` |

#### G7 — Thông báo

| Mã | Chức năng | Tác nhân | Đầu vào → đầu ra | Xử lý chính | API · màn hình |
|---|---|---|---|---|---|
| 7.1 | Xem thông báo | Tất cả | Token → danh sách thông báo | `NotificationSyncService` vật chất hóa thông báo từ dữ liệu nghiệp vụ khi mở hộp thư; mỗi sự kiện có khóa trong `link` để không trùng | `GET /api/notifications` · chuông, `/notifications` |
| 7.2 | Đánh dấu đã đọc | Tất cả | `notificationId` hoặc tất cả → cập nhật `is_read` | Chỉ thao tác trên thông báo của mình | `PATCH /api/notifications/{id}/read`, `/read-all` |
| 7.3 | Sinh thông báo tự động | HT | Dữ liệu hóa đơn, phản ánh, công việc, đăng ký xe → thông báo | Sinh theo vai trò: cư dân nhận hóa đơn/phản hồi/duyệt xe; KTV nhận việc; kế toán/quản lý nhận việc chờ duyệt | Nội bộ `NotificationSyncService` |

#### G8 — Báo cáo & thống kê

| Mã | Chức năng | Tác nhân | Đầu vào → đầu ra | Xử lý chính | API · màn hình |
|---|---|---|---|---|---|
| 8.1 | Tổng quan | BQL/KT/ADM | Kỳ báo cáo → KPI | Tổng hộ, nhân khẩu, phải thu, đã thu, dư nợ, phiếu chưa thu, phản ánh mới/đang mở, việc chờ | `GET /api/stats/overview` · `/admin` |
| 8.2 | Doanh thu | BQL/KT | Năm → 12 điểm tháng | Cộng `amountDue`/`amountPaid` theo kỳ của khoản thu | `GET /api/stats/revenue` · `/statistics` |
| 8.3 | Công nợ | BQL/KT | — → dư nợ theo khoản thu | Nhóm theo `feeId`, sắp xếp dư nợ giảm dần | `GET /api/stats/debts` · `/statistics` |
| 8.4 | Phản ánh | BQL/KT | Năm, quý → số lượng | Đếm theo trạng thái/loại, phục vụ báo cáo quý | `GET /api/stats/feedbacks` · `/statistics` |
| 8.5 | Bảo trì | BQL/ADM | — → số liệu thiết bị/công việc | Đếm thiết bị theo trạng thái, công việc theo trạng thái/ưu tiên | `GET /api/stats/maintenance` · `/statistics` |
| 8.6 | Cư dân | BQL/ADM | — → số hộ, nhân khẩu | Đếm hộ theo trạng thái, nhân khẩu theo trạng thái cư trú | `GET /api/stats/residents` · `/statistics` |

### 1.4 Quan hệ giữa các thành phần chức năng

#### a) Quan hệ dữ liệu (shared entities)

```
users 1──0..1 residents          users 1──0..1 technicians
households 1──n residents        households 1──n residence_changes
households 1──n payments         fees 1──n payments
payments 1──n payment_transactions
households 1──n utility_bills
households 1──n vehicles         vehicles 1──0..1 parking_cards
households 1──n vehicle_registrations  ──duyệt──► vehicles
households 1──n feedbacks        residents 1──n feedbacks
equipment 1──n maintenance_schedules   equipment 1──n maintenance_tasks
maintenance_schedules 1──n maintenance_tasks   technicians 1──n maintenance_tasks
users 1──n notifications
```

| Thực thể | Nhóm sở hữu | Được dùng bởi | Vai trò |
|---|---|---|---|
| `users` | G1 | Tất cả | Danh tính, vai trò, liên kết `resident_id`/`technician.user_id` |
| `households` | UC01 | UC02, UC03, UC05 | Chủ thể của hóa đơn, phản ánh, đăng ký xe |
| `residents` | UC01 | G1, UC03 | Tài khoản cư dân, người gửi phản ánh |
| `fees` → `payments` → `payment_transactions` | UC02 | G8 | Chuỗi nghĩa vụ → giao dịch → duyệt |
| `vehicles` | UC05 | UC02 | Phí gửi xe tháng được tính vào khoản thu |
| `equipment` → `maintenance_*` | UC04 | G7, G8 | Công việc, thông báo, thống kê |
| `feedbacks` | UC03 | G7, G8 | Thông báo phản hồi, thống kê quý |
| `notifications` | G7 | Tất cả | Đích đến của sự kiện từ 5 nghiệp vụ |

#### b) Luồng xuyên tầng (một request đi qua những thành phần nào)

```text
Trang React (pages/ hoặc features/)
   → lib/apiClient.js  (gắn Bearer token, xử lý 401)
   → lib/resources.js  (path + normalize)
   → Controller        (@Valid, @PreAuthorize, trả DTO)
   → Service           (@Transactional, quy tắc nghiệp vụ, kiểm tra sở hữu)
   → Repository        (Spring Data JPA)
   → Entity ↔ MySQL
```

#### c) Ví dụ: duyệt đăng ký gửi xe (UC05) — quan hệ giữa các thành phần

1. Cư dân gửi `POST /api/vehicle-registrations`; `VehicleRegistrationController` nhận DTO, `VehicleRegistrationService`
   kiểm tra hộ `ACTIVE`, biển số chưa chờ duyệt/chưa thuộc hộ khác, lưu `PENDING`.
2. Ban quản lý mở `/vehicles/registrations`; `VehicleRegistrations.jsx` gọi `GET /api/vehicle-registrations`.
3. Duyệt: `PATCH /{id}/approve` → service kiểm tra `PENDING`, tạo `vehicles` nếu chưa có, gọi
   `ParkingCardService.issueFor` để cấp thẻ, cập nhật `APPROVED`, tất cả trong một transaction.
4. `NotificationSyncService` sinh thông báo cho cư dân khi họ mở hộp thư; `StatsService` đọc dữ liệu
   để hiển thị thống kê.
5. Từ chối: bắt buộc lý do, lưu `REJECTED` + `rejectReason`.

#### d) Ma trận quan hệ giữa 8 nhóm (đọc ↔ ghi dữ liệu)

| Từ \ Đến | G1 | UC01 | UC02 | UC03 | UC04 | UC05 | G7 | G8 |
|---|---|---|---|---|---|---|---|---|
| G1 | — | cấp tài khoản | — | — | — | — | gửi thông báo | — |
| UC01 | liên kết nhân khẩu | — | cung cấp hộ | cung cấp hộ/nhân khẩu | — | cung cấp hộ | sự kiện | số hộ/khẩu |
| UC02 | người thu | hộ nộp | — | — | — | đọc phí xe | sự kiện hóa đơn | doanh thu/công nợ |
| UC03 | người gửi | hộ/nhân khẩu | — | — | — | — | sự kiện phản hồi | thống kê quý |
| UC04 | người nhận việc | — | — | — | — | — | sự kiện giao việc | thống kê bảo trì |
| UC05 | người gửi | hộ | phí tháng | — | — | — | sự kiện duyệt | số xe/thẻ |
| G7 | người nhận | — | — | — | — | — | — | — |
| G8 | — | đọc | đọc | đọc | đọc | đọc | — | — |

---

## 2. Sơ đồ 2 — Biểu đồ gói UML

### 2.1 Hình vẽ

![Biểu đồ gói UML BlueMoon](package-diagram.png)

Ghi chú ký hiệu:

- **Package** vẽ theo ký hiệu UML (folder). Gói `ui.*` thuộc frontend (`src/`); các gói còn lại thuộc
  backend (`com.bluemoon.*`).
- **Mũi tên nét đứt + đầu mở** = quan hệ phụ thuộc «use»: `A ..> B` nghĩa là A dùng B.
- **5 tầng** xếp từ trên xuống: Trình bày → API → Nghiệp vụ → Dữ liệu → Lưu trữ.
- **Shared kernel** (`dto`, `exception`, `enums`) là các gói lá dùng chung, không thuộc một tầng nghiệp vụ nào.

### 2.2 Mục đích/nhiệm vụ từng gói

#### Frontend — `frontend/src/`

| Gói | Tầng | Nhiệm vụ | Phụ thuộc vào | Thành phần tiêu biểu |
|---|---|---|---|---|
| `ui.app` | 1 | Composition root: `AppProvider`, router theo vai trò, `AdminLayout`, `ResidentLayout`, `Protected`, context `useApp` | `ui.pages`, `ui.features`, `ui.components`, `ui.lib` | `App.jsx`, `app/*.jsx` |
| `ui.pages` | 1 | Các trang quản trị hiện có (giữ nguyên vị trí theo quy ước) | `ui.features` (api/constants), `ui.components`, `ui.lib` | `Dashboard`, `Households`, `Residents`, `Changes`, `Fees`, `Payments`, `Bills`, `Vehicles`, `Statistics`, `Account`, `Login`, `Register` |
| `ui.features` | 1 | Mô-đun theo nghiệp vụ, mỗi mô-đun tự chứa `api.js`, `constants.js`, `pages/`, `components/`; **không import chéo** giữa các feature | `ui.components`, `ui.lib` | `households/`, `fees/`, `feedbacks/`, `maintenance/`, `vehicles/`, `notifications/`, `reports/` |
| `ui.components` | 1 | UI kit dùng chung: Modal, Toast, Icons, Button/Field/Table/Badge… | `ui.lib` (`format`) | `ui.jsx`, `Modal.jsx`, `Toast.jsx`, `Icons.jsx` |
| `ui.lib` | 1 | Hạ tầng phía client: HTTP, registry endpoint, auth/token, format, cấu hình | Không phụ thuộc package nội bộ nào (chỉ `fetch`, `localStorage`) | `apiClient.js`, `resources.js`, `auth.js`, `format.js`, `config.js` |

#### Backend — `backend/src/main/java/com/bluemoon/`

| Gói | Tầng | Nhiệm vụ | Phụ thuộc vào | Thành phần tiêu biểu |
|---|---|---|---|---|
| `controller` | 2 | Ánh xạ HTTP: nhận `@Valid` request, `@PreAuthorize`, trả `ResponseEntity<DTO>` | `service`, `dto` | 20 controller (`AuthController`, `HouseholdController`, …) |
| `config` | 2 | Cấu hình hạ tầng: CORS toàn cục, kiểm tra kết nối CSDL; không chứa nghiệp vụ | — (không phụ thuộc gói nghiệp vụ) | `CorsConfig`, `DatabaseConnection` |
| `service` | 3 | Toàn bộ quy tắc nghiệp vụ, transaction, kiểm tra quyền sở hữu dữ liệu, map entity ↔ DTO | `repository`, `entity`, `dto`, `enums`, `exception`, `security` | `FeeService`, `PaymentService`, `FeedbackService`, `MaintenanceTaskService`, `VehicleRegistrationService`, `StatsService`, … |
| `security` | 3 | Xác thực: JWT, BCrypt, filter, `SecurityConfig`, `UserDetailsService` | `repository`, `entity`, `dto` | `JwtTokenProvider`, `JwtAuthFilter`, `SecurityConfig`, `UserDetailsServiceImpl` |
| `repository` | 4 | Truy cập dữ liệu qua Spring Data JPA: truy vấn dẫn xuất, `@Query` JPQL, phân trang | `entity`, `enums` | 17 `JpaRepository` |
| `entity` | 4 | Ánh xạ 17 bảng MySQL, quan hệ khóa ngoại, vòng đời dữ liệu | `enums` | `HouseholdEntity`, `PaymentEntity`, `FeedbackEntity`, … |
| `dto` | Kernel | Hợp đồng dữ liệu vào/ra API: request/response record, `PageResponse`, `ErrorResponse`; không lộ entity/password | `enums` | `dto/auth`, `dto/household`, `dto/fee`, `dto/payment`, `dto/maintenance`, … |
| `exception` | Kernel | Lỗi nghiệp vụ có mã ổn định, ánh xạ HTTP, không lộ stack trace | `dto` (`ErrorResponse`) | `BusinessException`, `ResourceNotFoundException`, `GlobalExceptionHandler` |
| `enums` | Kernel | Từ vựng dùng chung: vai trò, trạng thái, ưu tiên, tần suất, loại phản ánh | — | `Priority`, `FeedbackCategory`, `MaintenanceFrequency`, `TechnicianStatus` |

#### Lưu trữ

| Thành phần | Nhiệm vụ |
|---|---|
| `MySQL 8 — bluemoon_db` | 17 bảng nghiệp vụ, InnoDB, `utf8mb4`; truy cập qua JPA/JDBC từ `repository` |

### 2.3 Danh sách phụ thuộc giữa các gói

| # | Từ | Đến | Loại | Lý do |
|---|---|---|---|---|
| 1 | `ui.app` | `ui.pages` | «use» | Router import các trang |
| 2 | `ui.app` | `ui.features` | «use» | Router import trang của các feature, layout dùng NotificationBell |
| 3 | `ui.pages` | `ui.features` | «use» | Trang cũ dùng `api.js`/`constants.js` của feature |
| 4 | `ui.pages` | `ui.components` | «use» | Dùng UI kit |
| 5 | `ui.pages` | `ui.lib` | «use» | `format`, `auth`, `apiClient` |
| 6 | `ui.features` | `ui.components` | «use» | Dùng UI kit |
| 7 | `ui.features` | `ui.lib` | «use» | `apiClient`, `resources`, `format` |
| 8 | `ui.components` | `ui.lib` | «use» | `format` cho nhãn/trạng thái |
| 9 | `ui.lib` | `controller` | «use» (REST) | Gọi `/api` bằng `fetch` + Bearer token |
| 10 | `controller` | `service` | «use» | Chuyển request đã validate cho nghiệp vụ |
| 11 | `controller` | `dto` | «use» | Request/response DTO |
| 12 | `service` | `repository` | «use» | Đọc/ghi dữ liệu |
| 13 | `service` | `entity` | «use» | Ánh xạ entity ↔ DTO, kiểm tra quan hệ |
| 14 | `service` | `security` | «use» | `AuthService` dùng `JwtTokenProvider` |
| 15 | `service` | `dto` | «use» | Map request/response |
| 16 | `service` | `exception` | «use» | Ném lỗi nghiệp vụ |
| 17 | `service` | `enums` | «use» | Ưu tiên, loại phản ánh, tần suất |
| 18 | `security` | `repository` | «use» | Tải tài khoản khi xác thực |
| 19 | `security` | `entity` | «use» | Ánh xạ `UserEntity` |
| 20 | `security` | `dto` | «use» | Trả `ErrorResponse` khi 401/403 |
| 21 | `repository` | `entity` | «use» | Kiểu dữ liệu trả về |
| 22 | `repository` | `enums` | «use» | Truy vấn theo trạng thái enum |
| 23 | `entity` | `enums` | «use» | Trường trạng thái/ưu tiên |
| 24 | `dto` | `enums` | «use» | Kiểu enum trong response |
| 25 | `exception` | `dto` | «use» | `ErrorResponse`, `FieldError` |
| 26 | `repository` | `MySQL` | JPA/JDBC | Truy vấn CSDL |

> Trong hình chỉ vẽ các phụ thuộc chính để không rối; các phụ thuộc nội bộ tầng 1 được ghi trong legend.

### 2.4 Kiểm tra quy tắc thiết kế

#### a) Không có vòng lặp (acyclic)

Đồ thị phụ thuộc là DAG. Một thứ tự topo hợp lệ:

```text
enums → dto → exception
lib → components → features → pages → app
controller → service → repository → entity → enums
repository → MySQL
```

Kiểm tra nhanh: không có cặp `A ..> B` và `B ..> A`; không có chu trình qua kernel vì kernel chỉ có
`exception → dto → enums` và không trỏ ngược lên tầng nào.

#### b) Tầng dưới không phụ thuộc tầng trên

| Cặp bị cấm | Kết quả |
|---|---|
| `repository` → `service`/`controller` | Không có |
| `entity` → `repository`/`service`/`controller` | Không có |
| `service` → `controller` | Không có |
| `controller` → `repository`/`entity` | Không có trong thiết kế chuẩn |
| `ui.*` → backend service/repository | Không có; chỉ `ui.lib` → `controller` qua HTTP |
| kernel → tầng nghiệp vụ | Không có |

#### c) Không phụ thuộc bỏ qua tầng

- `controller` chỉ gọi `service` và dùng `dto`; không gọi `repository`.
- `service` chỉ gọi `repository`/`entity`; không gọi `controller`.
- `repository` chỉ dùng `entity`/`enums`; không gọi `service`.
- `ui.lib` chỉ gọi `controller`; không gọi trực tiếp `service`.

**Ngoại lệ có chủ đích:** các gói kernel (`dto`, `exception`, `enums`) được mọi tầng dùng trực tiếp.
Đây là mẫu *shared kernel*: kernel là lá, không phụ thuộc tầng nào, nên không tạo phụ thuộc vòng
và không làm mất tính định hướng của 5 tầng. Nếu coi kernel là một tầng thì mới thấy “bỏ tầng”;
trong thiết kế này kernel nằm ngoài trục tầng.

#### d) Các quy tắc khác

| Quy tắc | Cách đáp ứng |
|---|---|
| Gói cùng tầng không phụ thuộc lẫn nhau (trừ chiều đã định) | `ui.pages` → `ui.features` là một chiều; `features` không import chéo nhau; `service` → `security` một chiều |
| Gói dưới không biết gói trên | `entity`/`repository` không import `controller`/`service` |
| Phụ thuộc ổn định | Tầng trên phụ thuộc hợp đồng DTO/interface của tầng dưới, không phụ thuộc chi tiết triển khai |
| Cohesion cao | Mỗi gói một trách nhiệm: HTTP, nghiệp vụ, truy cập dữ liệu, ánh xạ bảng, hợp đồng dữ liệu |
| Không lộ chi tiết | Controller không trả entity; DTO không chứa password; exception không trả stack trace |

### 2.5 Đối chiếu với mã nguồn hiện tại (các điểm lệch cần biết)

Sơ đồ trên là **kiến trúc logic chuẩn** theo spec §4.2 và `docs/quy-uoc-code.md` §1.3. Khi kiểm tra
import thực tế, còn một số điểm lệch nhỏ; nêu để minh bạch và có hướng sửa:

| Vị trí | Hiện trạng | Ảnh hưởng | Hướng xử lý |
|---|---|---|---|
| `HouseholdController`, `ResidentController` | Hai endpoint `/me` tự gọi `UserRepository`/`ResidentRepository` để suy ra hộ/nhân khẩu | Controller bỏ qua service (vi phạm “controller không truy vấn DB”) | Chuyển logic vào `HouseholdService.getMine(username)` / `ResidentService.getMine(username)` |
| `FeedbackController`, `ParkingCardController`, `VehicleRegistrationController` | Dùng enum lồng trong entity (`FeedbackEntity.Status`, `ParkingCardEntity.Status`, `VehicleRegistrationEntity.Status`) làm `@RequestParam` | Controller phụ thuộc `entity` | Chuyển các enum trạng thái sang `enums/` hoặc nhận `String` và parse ở service |
| 24 tệp trong `pages/`, `features/` | Import `useApp` từ `App.jsx` (composition root) | Ở mức import, đây là cạnh đi lên từ trang/feature tới app shell | Tách `AppContext` sang `lib/appContext.js` để phụ thuộc đi xuống `lib`; hoặc truyền props/hook từ layout |
| `AuthService` → `security.JwtTokenProvider` | Service dùng tiện ích JWT | Cùng tầng nghiệp vụ, không tạo vòng lặp | Giữ nguyên; nếu muốn sạch hơn, tách interface `TokenIssuer` |
| `SecurityConfig` → `dto.ErrorResponse` | Bộ lọc bảo mật trả lỗi bằng DTO | Truy cập kernel, được phép theo mẫu shared kernel | Giữ nguyên |

Các điểm trên không làm thay đổi bức tranh 5 tầng; nếu cần sơ đồ **đúng 100% import hiện tại**, có thể
thêm các mũi tên đỏ `controller → repository` (2 controller) và `controller → entity` (3 controller)
kèm ghi chú “technical debt”. Bản trong tài liệu này giữ sơ đồ sạch để dùng cho báo cáo/bảo vệ.

---

## 3. Cách render và chèn vào báo cáo

### 3.1 Render bằng PlantUML

```bash
# PNG cho báo cáo/slide (scale 2 để nét)
java -jar plantuml.jar -tpng -scale 2 docs/architecture/function-hierarchy.puml
java -jar plantuml.jar -tpng -scale 2 docs/architecture/package-diagram.puml

# SVG để phóng to không vỡ
java -jar plantuml.jar -tsvg docs/architecture/function-hierarchy.puml
java -jar plantuml.jar -tsvg docs/architecture/package-diagram.puml
```

Nếu có Graphviz (`dot`), bỏ dòng `!pragma layout smetana` trong `package-diagram.puml` để PlantUML
dùng Graphviz. Nếu không có Graphviz, giữ nguyên `smetana` (PlantUML tự layout, không cần cài thêm).

### 3.2 Chèn vào LaTeX (`docs/report/report.tex`)

Thêm vào Chương 4, sau mục “Kiến trúc hệ thống”:

```latex
\begin{figure}[h]
\centering
\includegraphics[width=\textwidth]{package-diagram.png}
\caption{Biểu đồ gói UML của hệ thống BlueMoon}
\label{fig:package}
\end{figure}
```

Nếu muốn hình lớn hơn, dùng trang ngang:

```latex
\usepackage{pdflscape}
\begin{landscape}
\begin{figure}[p]
\centering
\includegraphics[width=\linewidth]{package-diagram.png}
\caption{Biểu đồ gói UML — 5 tầng và shared kernel}
\end{figure}
\end{landscape}
```

Với sơ đồ phân cấp 8 nhóm, nên dùng `\includegraphics[width=\textwidth]{function-hierarchy.png}`
trong một trang ngang hoặc phóng to khi trình bày; chữ trong hình giữ nguyên khi phóng PNG/SVG.

---

## 4. Phụ lục — Đối chiếu nhanh chức năng ↔ mã nguồn

| Nhóm | Controller | Service | Repository/Entity chính | Trang/Feature |
|---|---|---|---|---|
| G1 | `AuthController`, `UserController` | `AuthService`, `UserService` | `UserRepository`, `UserEntity` | `Login.jsx`, `Register.jsx`, `Account.jsx`, `app/` |
| UC01 | `HouseholdController`, `ResidentController`, `ResidenceChangeController` | `HouseholdService`, `ResidentService`, `ResidenceChangeService` | `Household*`, `Resident*`, `ResidenceChange*` | `pages/Households.jsx`, `Residents.jsx`, `Changes.jsx`, `features/households/` |
| UC02 | `FeeController`, `PaymentController`, `TransactionController`, `UtilityBillController` | `FeeService`, `PaymentService`, `UtilityBillService` | `Fee*`, `Payment*`, `PaymentTransaction*`, `UtilityBill*` | `pages/Fees.jsx`, `Payments.jsx`, `Bills.jsx`, `features/fees/` |
| UC03 | `FeedbackController` | `FeedbackService` | `FeedbackRepository`, `FeedbackEntity` | `features/feedbacks/` |
| UC04 | `EquipmentController`, `MaintenanceScheduleController`, `MaintenanceTaskController`, `TechnicianController` | `EquipmentService`, `MaintenanceScheduleService`, `MaintenanceTaskService`, `TechnicianService` | `Equipment*`, `MaintenanceSchedule*`, `MaintenanceTask*`, `Technician*` | `features/maintenance/` |
| UC05 | `VehicleController`, `VehicleRegistrationController`, `ParkingCardController` | `VehicleService`, `VehicleRegistrationService`, `ParkingCardService` | `Vehicle*`, `VehicleRegistration*`, `ParkingCard*` | `pages/Vehicles.jsx`, `features/vehicles/` |
| G7 | `NotificationController` | `NotificationService`, `NotificationSyncService` | `NotificationRepository`, `NotificationEntity` | `features/notifications/` |
| G8 | `StatsController` | `StatsService` | đọc 8 repository | `pages/Dashboard.jsx`, `Statistics.jsx`, `features/reports/` |

---

*Tài liệu này chỉ mô tả thiết kế; không thay đổi mã nguồn. Khi hành vi/API/schema thay đổi, cập nhật
lại sơ đồ và bảng phụ thuộc tương ứng.*
