# Giao diện quản lý chung cư BlueMoon (React + Vite)

Frontend viết bằng React 19 + Vite 8, dùng react-router-dom (HashRouter) với hai cổng: Admin Portal và Resident WebApp.

## Cài đặt và chạy

```bash
cd frontend
npm install
npm run dev      # http://localhost:5173
npm run build    # xuất ra frontend/dist
npm run preview  # xem bản build
```

## Kết nối backend

Giao diện luôn gọi REST API thật tại `/api/...`; cần chạy backend cổng 8080 và MySQL trước.
Khi chạy `npm run dev`, Vite proxy `/api` sang `http://localhost:8080` (đổi bằng
`VITE_API_PROXY_TARGET` trong `.env.local`). Có thể đặt `VITE_API_BASE_URL` khi frontend chạy tách backend.

Không còn chế độ dữ liệu mẫu: khi API lỗi, màn hình hiện trạng thái lỗi và nút thử lại;
không tự điền dữ liệu mẫu, không ghi dữ liệu nghiệp vụ vào `localStorage` (chỉ lưu token).

## Lớp gọi API

| File | Việc cần sửa khi mở rộng |
| --- | --- |
| `src/lib/config.js` | Base URL, timeout API |
| `src/lib/apiClient.js` | Header, token, parse lỗi chung |
| `src/lib/resources.js` | **Khai báo path/action và chuẩn hoá response tại đây** |
| `src/features/<domain>/api.js` | Hàm gọi API của từng phân hệ; component không gọi `fetch` trực tiếp |

`listPath`, `entityPath`, `actionPath`, `actionMethod` lấy đường dẫn từ `resources.js`.
Response danh sách có thể là mảng hoặc `PageResponse` (`content`, `page`, `size`, `totalElements`, `totalPages`);
`normalizeMany` trả mảng rows cho cả hai dạng. Token chỉ nằm ở `localStorage` key `bluemoon_token`.

## Tài khoản dùng thử

- `admin` / `123456` — ADMIN (quản lý tài khoản tại `/users`)
- `quanly` / `123456` — MANAGER
- `ketoan` / `123456` — ACCOUNTANT
- `kythuat` / `123456` — TECHNICIAN
- `cudan` / `123456` — RESIDENT (gắn nhân khẩu 1)

Có thể đăng ký tài khoản cư dân mới từ màn hình đăng nhập; ADMIN cần vào `/users` để gán tài khoản với nhân khẩu trước khi cổng cư dân dùng được.

## Cấu trúc

```text
src/
├── main.jsx, App.jsx        # entry, provider, router, route guard
├── app/                     # AdminLayout, ResidentLayout, ResidentHome
├── components/              # Icons, Modal, Toast, UI dùng chung
├── features/<domain>/       # api.js + pages cho từng phân hệ
├── pages/                   # các màn hình chính (Users, Fees, Households, ...)
├── lib/                     # apiClient, resources, auth, format
└── styles.css               # design system
```

## Kiểm tra

Frontend chưa có test runner tự động; kiểm tra bằng `npm run build` và chạy tay các luồng chính.
Quy ước cập nhật tài liệu API: `docs/api-conventions.md`.
