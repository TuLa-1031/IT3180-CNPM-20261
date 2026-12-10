# Database — BlueMoon

## Máy sạch: chạy đúng một file

```bash
mysql --default-character-set=utf8mb4 -u root -p < database/init_database.sql
```

`--default-character-set=utf8mb4` là **bắt buộc** nếu terminal đang dùng charset khác:
thiếu cờ này, dữ liệu tiếng Việt sẽ bị lỗi font khi nạp (dù file đã lưu UTF-8).

File `init_database.sql` (v3.1, 10/12) tạo database `bluemoon_db`, **17 bảng** và dữ liệu
mẫu, gồm:

| Nhóm | Bảng |
|---|---|
| UC00 | `users`, `notifications` |
| UC01 | `households`, `residents`, `residence_changes` |
| UC02 | `fees`, `payments`, `payment_transactions`, `utility_bills` |
| UC03 | `feedbacks` |
| UC04 | `equipment`, `technicians`, `maintenance_schedules`, `maintenance_tasks` |
| UC05 | `vehicles`, `vehicle_registrations`, `parking_cards` |

Chạy lại file này nhiều lần vẫn an toàn (`CREATE TABLE IF NOT EXISTS`, `INSERT IGNORE`,
khóa ngoại thêm sau khi kiểm tra `information_schema`).

## Tài khoản demo

Mật khẩu của cả 5 tài khoản là `123456`.

| Tài khoản | Vai trò |
|---|---|
| `admin` | ADMIN |
| `quanly` | MANAGER |
| `ketoan` | ACCOUNTANT |
| `kythuat` | TECHNICIAN |
| `cudan` | RESIDENT (gắn nhân khẩu 1 — hộ `BM-0601`) |

## `database/migrations/` — chỉ là lịch sử

Từ v3.1, toàn bộ nội dung migration đã được gộp vào `init_database.sql`. Các file trong
`migrations/` được giữ để tra cứu lịch sử, **không chạy lại** trên database đã tạo bằng v3.1:

| File | Nội dung | Đã gộp |
|---|---|---|
| `20261127-uc00-auth.sql` | `users.role/status/resident_id`, tài khoản mẫu | ✅ |
| `20261127-uc03-feedbacks.sql` | `feedbacks` | ✅ |
| `20261127-uc04-maintenance.sql` | `equipment`, `technicians`, `maintenance_schedules`, `maintenance_tasks` | ✅ |
| `20261127-uc05-vehicle-registrations.sql` | `vehicle_registrations`, `parking_cards` | ✅ |
| `20261201-uc02-payment-transactions.sql` | `payment_transactions` | ✅ |
| `20261205-uc00-notifications.sql` | `notifications` | ✅ |
| `20261210-uc02-transaction-code.sql` | `payment_transactions.transaction_code` | ✅ |

Lý do không chạy lại: `20261127-uc00-auth.sql` dùng `ALTER TABLE ... ADD COLUMN resident_id`
nên sẽ báo lỗi trùng cột trên database v3.1. Trước v3.1, quy trình là chạy `init` rồi chạy
lần lượt từng migration; quy trình đó đã thay bằng một file duy nhất.

## `database/seed/`

Seed riêng của từng nghiệp vụ, dùng `INSERT IGNORE` để chạy lại không lỗi. Seed UC01 và UC04 đã
được gộp sẵn vào `init_database.sql`; seed UC02/UC03/UC05 sẽ được bổ sung khi có (G4 ngày 1–2).
