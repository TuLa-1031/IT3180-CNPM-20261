---
marp: true
theme: default
paginate: true
title: BlueMoon — Quản lý chung cư
---

<!--
Dàn ý slide thuyết trình (Marp). Xuất PDF bằng: npx @marp-team/marp-cli docs/slides.md -o docs/slides.pdf
Luôn cập nhật số liệu (test, endpoint) ngay trước buổi báo cáo.
-->

# BlueMoon
## Phần mềm quản lý chung cư

Nhóm 5 thành viên · Spring Boot 3.4 + React 19 + MySQL
Ngày báo cáo: 13/12/2026

> Ghi chú: nói ngắn 30 giây — bài toán, phạm vi, kết quả.

---

## Bài toán

Ban quản trị chung cư đang quản lý bằng sổ sách/bảng tính rời rạc:

- Hộ khẩu, nhân khẩu, biến động tạm trú/tạm vắng
- Thu phí hàng tháng, công nợ, đối chiếu thanh toán
- Phản ánh của cư dân bị thất lạc
- Bảo trì thiết bị không có lịch sử
- Gửi xe, cấp/khóa thẻ thủ công

**Hệ quả:** chậm, dễ sai số, khó tra cứu, cư dân không biết tình trạng yêu cầu.

---

## Mục tiêu và phạm vi

Xây một hệ thống web cho **5 nghiệp vụ chính**:

| Mã | Nghiệp vụ | Vai trò chính |
|---|---|---|
| UC01 | Hộ gia đình, nhân khẩu, biến động | Ban quản lý |
| UC02 | Khoản thu, thu phí, công nợ | Kế toán |
| UC03 | Phản ánh, yêu cầu dịch vụ | Cư dân + BQL |
| UC04 | Thiết bị, lịch và công việc bảo trì | BQL + Kỹ thuật |
| UC05 | Đăng ký gửi xe, thẻ gửi xe | Cư dân + BQL |

Ngoài ra: đăng nhập/phân quyền, thông báo trong ứng dụng, thống kê, cổng cư dân.

---

## Tác nhân và phân quyền

| Vai trò | Được làm gì |
|---|---|
| ADMIN | Toàn quyền, quản lý tài khoản |
| MANAGER | Nghiệp vụ cư dân, duyệt phản ánh/đăng ký xe, bảo trì |
| ACCOUNTANT | Ghi nhận và **duyệt thanh toán**, thu hộ; chỉ đọc phần khác |
| TECHNICIAN | Xem việc được giao, cập nhật tiến độ |
| RESIDENT | Xem dữ liệu hộ mình, gửi phản ánh, đăng ký xe, nộp tiền |

**Nguyên tắc:** quyền kiểm ở backend; `householdId` lấy từ token, không tin client.

---

## Kiến trúc

- **Backend:** Spring Boot 3.4, Spring Security + JWT, Spring Data JPA, Java 21
- **Frontend:** React 19 + Vite 8, HashRouter, CSS nội bộ (không thư viện UI ngoài)
- **Database:** MySQL 8, **17 bảng**, khóa ngoại + ENUM trạng thái
- **Tích hợp:** mọi HTTP qua `lib/apiClient.js`, registry endpoint ở `lib/resources.js`

```
React (5173)  ──HTTP/JSON──►  Spring Boot (8080)  ──JPA──►  MySQL (bluemoon_db)
     ▲                              │
     └──── JWT Bearer token ────────┘
```

---

## Dữ liệu

17 bảng chia theo nghiệp vụ:

- UC00: `users`, `notifications`
- UC01: `households`, `residents`, `residence_changes`
- UC02: `fees`, `payments`, `payment_transactions`, `utility_bills`
- UC03: `feedbacks`
- UC04: `equipment`, `technicians`, `maintenance_schedules`, `maintenance_tasks`
- UC05: `vehicles`, `vehicle_registrations`, `parking_cards`

Một file `database/init_database.sql` tạo đủ 17 bảng + dữ liệu demo, chạy lại không lỗi.

---

## API

**94 endpoint** REST, nhóm theo nghiệp vụ.

- Chuẩn chung: JSON, `Authorization: Bearer`, phân trang `page/size`
- Lỗi nghiệp vụ có `code` ổn định (`VALIDATION_ERROR`, `DUPLICATE_CODE`,
  `HOUSEHOLD_INACTIVE`, `PAYMENT_OVERPAY`, `REGISTRATION_NOT_PENDING`, `CARD_ALREADY_LOCKED`,
  `TASK_INVALID_STATE`, `FEEDBACK_INVALID_STATE`…)
- Kiểm sở hữu dữ liệu trong service (cư dân – hộ; kỹ thuật – việc của mình)
- Duyệt thanh toán idempotent: duyệt lại trả `409`, không cộng trùng

---

## Bảo mật

- Mật khẩu băm **BCrypt**, không trả ra API
- JWT HMAC-SHA256, hạn 8 giờ, lưu `localStorage`
- Phân quyền 2 lớp: `SecurityConfig` theo nhóm endpoint + `@PreAuthorize` theo method
- Kiểm sở hữu: `ResidentScope` lấy hộ/nhân khẩu từ tài khoản
- CORS cấu hình tập trung; không lộ stack trace ra client
- Ghi nhận người thực hiện: `recorded_by`, `approved_by`, `processed_by`, `accepted_by`

---

## Giao diện

**Cổng nhân viên** (9 nhóm menu theo vai trò):
Bảng điều khiển · Thống kê · Hộ/Nhân khẩu/Biến động · Khoản thu/Thu phí/Thu hộ ·
Phản ánh · Thiết bị/Lịch/Công việc · Phương tiện/Đăng ký gửi xe/Thẻ gửi xe · Thông báo · Tài khoản

**Cổng cư dân** (6 màn hình):
Trang chủ · Hộ của tôi (kèm thành viên hộ) · Hóa đơn · Phản ánh · Gửi xe · Thông báo · Tài khoản

Mọi màn hình có đủ 3 trạng thái: đang tải, rỗng, lỗi.

---

## Demo 5 luồng

1. **Hộ/nhân khẩu:** thêm hộ → thêm nhân khẩu → ghi biến động chuyển đi
2. **Thu phí:** tạo khoản thu → sinh hóa đơn → nộp một phần → duyệt → công nợ
3. **Phản ánh:** cư dân gửi → BQL nhận xử lý → phản hồi → cư dân thấy trả lời
4. **Bảo trì:** tạo thiết bị/lịch/việc → giao kỹ thuật → kỹ thuật hoàn thành → nghiệm thu
5. **Gửi xe:** cư dân đăng ký → BQL duyệt (tạo xe + thẻ) → khóa/cấp lại thẻ

Kịch bản chi tiết: `docs/demo-script.md`.

---

## Kiểm thử

| Hạng mục | Kết quả |
|---|---|
| Backend `mvn test` (MySQL 8.4 thật, JDK 21) | **103/103 pass** |
| Frontend `npm run build` | Pass |
| Postman | 6 bộ `uc00`–`uc05`, phủ luồng + lỗi 400/401/403/404/409 |
| Dữ liệu sạch | `init_database.sql` v3.3: 17 bảng, chạy lại không lỗi |
| Kiểm phân quyền | Cư dân đọc hộ khác → 404; kế toán duyệt tiền; kỹ thuật 403 tài chính |

Lưu ý: không có CI tự động; frontend kiểm bằng build + chạy thật (theo quy ước nhóm).

---

## Hạn chế đã biết

- Không có 2FA; không mã hóa dữ liệu tại chỗ
- Token lưu `localStorage` (rủi ro XSS, giảm thiểu bằng hạn ngắn)
- Phản ánh chưa liên kết công việc bảo trì → kỹ thuật đọc toàn bộ phản ánh (chỉ đọc)
- Thông báo đồng bộ khi gọi API, chưa đẩy thời gian thực
- Chưa có HTTPS/CI; chạy local cho phạm vi môn học

---

## Hướng phát triển

- Liên kết phản ánh ↔ công việc bảo trì, thông báo realtime (WebSocket)
- Thanh toán online (VNPay/MoMo), biên lai PDF
- Phân quyền chi tiết theo hộ (nhiều tài khoản/căn hộ)
- CI/CD, HTTPS, sao lưu định kỳ, giám sát
- Ứng dụng di động cho cư dân

---

## Kết luận

- Đủ **5 nghiệp vụ** end-to-end, **cổng cư dân** và **phân quyền backend**
- Dữ liệu thật, kiểm thử tự động + Postman, tài liệu đầy đủ
- Quy trình nhóm: nhánh theo giai đoạn, PR ≤ 400 dòng, review trước khi merge
- Sẵn sàng demo và bàn giao

## Q&A
