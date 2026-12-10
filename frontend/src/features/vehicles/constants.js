// Nhãn hiển thị cho UC05. Giá trị khớp enum backend (VehicleType, trạng thái yêu cầu và thẻ).
export const VEHICLE_TYPE = { MOTORBIKE: 'Xe máy', CAR: 'Ô tô' }

export const vehicleTypeOptions = Object.entries(VEHICLE_TYPE)

export const REGISTRATION_FILTER = [
  ['', 'Mọi trạng thái'], ['PENDING', 'Chờ duyệt'], ['APPROVED', 'Đã duyệt'], ['REJECTED', 'Từ chối']
]

export const CARD_FILTER = [
  ['', 'Mọi trạng thái'], ['ACTIVE', 'Đang hoạt động'], ['LOCKED', 'Đã khóa'], ['REPLACED', 'Đã thay thế']
]

export const requestCode = (id) => `YC-${String(id).padStart(4, '0')}`
export const errorText = (err) => err?.fieldErrors?.[0]?.message || err?.message || 'Có lỗi xảy ra'
