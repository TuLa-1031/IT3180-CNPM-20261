// Display helpers and enum labels shared by every screen.

export const num = (value) => Number(value || 0).toLocaleString('vi-VN')

export const money = (value) => `${num(value)} ₫`

export function date(value) {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return String(value)
  return `${String(d.getDate()).padStart(2, '0')}/${String(d.getMonth() + 1).padStart(2, '0')}/${d.getFullYear()}`
}

export function datetime(value) {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return String(value)
  return `${date(d)} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

export const STATUS = {
  ACTIVE: ['Đang hoạt động', 'green'],
  INACTIVE: ['Ngừng hoạt động', 'gray'],
  LOCKED: ['Đã khóa', 'red'],
  MOVED_OUT: ['Đã chuyển đi', 'gray'],
  UNPAID: ['Chưa nộp', 'red'],
  PARTIAL: ['Nộp một phần', 'gold'],
  PAID: ['Đã nộp', 'green'],
  OPEN: ['Đang thu', 'blue'],
  CLOSED: ['Đã kết thúc', 'gray'],
  PERMANENT: ['Thường trú', 'green'],
  TEMPORARY_RESIDENCE: ['Tạm trú', 'blue'],
  TEMPORARY_ABSENCE: ['Tạm vắng', 'gold'],
  MOVE_IN: ['Chuyển đến', 'green'],
  MOVE_OUT: ['Chuyển đi', 'gray'],
  ADMIN: ['Quản trị viên', 'blue'],
  MANAGER: ['Ban quản trị', 'blue'],
  ACCOUNTANT: ['Kế toán', 'gold'],
  TECHNICIAN: ['Kỹ thuật viên', 'blue'],
  RESIDENT: ['Cư dân', 'green'],
  PENDING: ['Chờ xử lý', 'gold'],
  APPROVED: ['Đã duyệt', 'green'],
  REJECTED: ['Từ chối', 'red'],
  NEW: ['Mới', 'blue'],
  IN_PROGRESS: ['Đang xử lý', 'gold'],
  RESOLVED: ['Đã giải quyết', 'green'],
  DONE: ['Hoàn thành', 'green'],
  CANCELLED: ['Đã hủy', 'gray'],
  PLANNED: ['Đã lên lịch', 'blue'],
  UNREAD: ['Chưa đọc', 'gold'],
  READ: ['Đã đọc', 'gray'],
  BROKEN: ['Hỏng', 'red'],
  MAINTENANCE: ['Đang bảo trì', 'gold'],
  REPLACED: ['Đã thay thế', 'gray']
}

export const FEE_TYPE = {
  SERVICE: ['Phí dịch vụ', 'blue'],
  MANAGEMENT: ['Phí quản lý', 'gold'],
  CONTRIBUTION: ['Đóng góp', 'green'],
  PARKING: ['Gửi xe', 'blue'],
  UTILITY: ['Thu hộ', 'gold']
}

export const CHANGE_TYPE = {
  TEMPORARY_RESIDENCE: ['Tạm trú', 'blue'],
  TEMPORARY_ABSENCE: ['Tạm vắng', 'gold'],
  MOVE_IN: ['Chuyển đến', 'green'],
  MOVE_OUT: ['Chuyển đi', 'gray']
}

export const SERVICE_TYPE = {
  ELECTRICITY: ['Tiền điện', 'gold'],
  WATER: ['Tiền nước', 'blue'],
  INTERNET: ['Internet', 'green']
}

// Nhãn dùng chung cho UC03/UC04 (G1-L3) — tránh mỗi trang tự khai một bản.
export const PRIORITY = {
  LOW: ['Thấp', 'gray'],
  MEDIUM: ['Trung bình', 'blue'],
  HIGH: ['Cao', 'gold'],
  URGENT: ['Khẩn cấp', 'red']
}

export const FREQUENCY = {
  MONTHLY: ['Hàng tháng', 'blue'],
  QUARTERLY: ['Hàng quý', 'blue'],
  HALF_YEARLY: ['6 tháng', 'gold'],
  YEARLY: ['Hàng năm', 'green']
}

export const CATEGORY = {
  ELECTRICITY: ['Điện', 'gold'],
  WATER: ['Nước', 'blue'],
  INTERNET: ['Internet', 'green'],
  ELEVATOR: ['Thang máy', 'blue'],
  CLEANING: ['Vệ sinh', 'green'],
  SECURITY: ['An ninh', 'red'],
  PARKING: ['Gửi xe', 'gold'],
  OTHER: ['Khác', 'gray']
}

export const enumMeta = (map, value) => map[value] || [value || '—', 'gray']
export const enumLabel = (map, value) => enumMeta(map, value)[0]

export const statusMeta = (value) => STATUS[value] || [value || '—', 'gray']
