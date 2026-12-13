import { apiClient } from '../../lib/apiClient'
import { actionMethod, actionPath, entityPath, listPath, normalizeMany, normalizeOne } from '../../lib/resources'

const call = (resource, path, options) =>
  apiClient.request(path, options).then((payload) => normalizeMany(resource, payload))

// Yêu cầu đăng ký gửi xe: cư dân tạo/xem của hộ mình; ban quản lý duyệt hoặc từ chối.
export const registrationsApi = {
  list: (params) => call('vehicleRegistrations', listPath('vehicleRegistrations', { size: 100, ...params })),
  create: (body) => apiClient.request(entityPath('vehicleRegistrations'), { method: 'POST', body })
    .then((payload) => normalizeOne('vehicleRegistrations', payload)),
  approve: (id) => apiClient.request(actionPath('vehicleRegistrations', 'approve', id), {
    method: actionMethod('vehicleRegistrations', 'approve')
  }).then((payload) => normalizeOne('vehicleRegistrations', payload)),
  reject: (id, reason) => apiClient.request(actionPath('vehicleRegistrations', 'reject', id), {
    method: actionMethod('vehicleRegistrations', 'reject'),
    body: { reason }
  }).then((payload) => normalizeOne('vehicleRegistrations', payload))
}

// Thẻ gửi xe: cư dân chỉ xem thẻ của hộ mình; ban quản lý khóa, cấp lại.
export const cardsApi = {
  list: (params) => call('parkingCards', listPath('parkingCards', { size: 100, ...params })),
  lock: (id, reason) => apiClient.request(actionPath('parkingCards', 'lock', id), {
    method: actionMethod('parkingCards', 'lock'),
    body: { reason }
  }).then((payload) => normalizeOne('parkingCards', payload)),
  reissue: (id) => apiClient.request(actionPath('parkingCards', 'reissue', id), {
    method: actionMethod('parkingCards', 'reissue')
  }).then((payload) => normalizeOne('parkingCards', payload))
}

// Phương tiện: GET /api/vehicles trả danh sách phẳng.
export const vehiclesApi = {
  list: () => call('vehicles', listPath('vehicles')),
  create: (body) => apiClient.request(entityPath('vehicles'), { method: 'POST', body })
    .then((payload) => normalizeOne('vehicles', payload)),
  setStatus: (id, status) => apiClient.request(actionPath('vehicles', 'status', id), {
    method: actionMethod('vehicles', 'status'),
    body: { status }
  }).then((payload) => normalizeOne('vehicles', payload)),
  // Danh sách hộ để chọn khi nhân viên thêm xe (dùng lib, không import chéo feature).
  households: () => call('households', listPath('households'))
}
