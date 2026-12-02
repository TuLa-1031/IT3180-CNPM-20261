// Nhãn hiển thị cho UC03. Giá trị khớp enum backend (FeedbackCategory, Priority, trạng thái phản ánh).
export const CATEGORY = {
  ELECTRICITY: 'Điện',
  WATER: 'Nước',
  INTERNET: 'Internet',
  ELEVATOR: 'Thang máy',
  CLEANING: 'Vệ sinh',
  SECURITY: 'An ninh',
  PARKING: 'Gửi xe',
  OTHER: 'Khác'
}

export const PRIORITY = {
  LOW: ['Thấp', 'gray'],
  MEDIUM: ['Trung bình', 'blue'],
  HIGH: ['Cao', 'gold'],
  URGENT: ['Khẩn cấp', 'red']
}

export const FEEDBACK_STATUS = ['NEW', 'IN_PROGRESS', 'RESOLVED', 'REJECTED']

export const categoryOptions = Object.entries(CATEGORY).map(([value, label]) => ({ value, label }))
export const priorityOptions = Object.entries(PRIORITY).map(([value, [label]]) => ({ value, label }))
