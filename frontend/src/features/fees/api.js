// UC02 data access: fees, payments, payment transactions, utility bills.
// Paths and response shapes live in lib/resources.js; components never call fetch directly.
import { apiClient } from '../../lib/apiClient'
import { actionMethod, actionPath, entityPath, listPath, normalizeMany, normalizeOne } from '../../lib/resources'

// Ba danh sách UC02 trả PageResponse; màn hình hiện chưa có phân trang riêng nên lấy tối đa 100 dòng.
const pageParams = (params) => ({ page: 0, size: 100, ...params })

export const feesApi = {
  list: (params) => apiClient.request(listPath('fees', pageParams(params))).then((payload) => normalizeMany('fees', payload)),
  get: (id) => apiClient.request(entityPath('fees', id)).then((payload) => normalizeOne('fees', payload)),
  create: (body) => apiClient.request(entityPath('fees'), { method: 'POST', body })
    .then((payload) => normalizeOne('fees', payload)),
  update: (id, body) => apiClient.request(entityPath('fees', id), { method: 'PUT', body })
    .then((payload) => normalizeOne('fees', payload)),
  remove: (id) => apiClient.request(entityPath('fees', id), { method: 'DELETE' }),
  action: (action, id, body) => apiClient.request(actionPath('fees', action, id), {
    method: actionMethod('fees', action),
    body
  })
}

export const paymentsApi = {
  list: (params) => apiClient.request(listPath('payments', pageParams(params)))
    .then((payload) => normalizeMany('payments', payload)),
  get: (id) => apiClient.request(entityPath('payments', id)).then((payload) => normalizeOne('payments', payload)),
  transactions: (id) => apiClient.request(actionPath('payments', 'transactions', id))
    .then((payload) => normalizeMany('transactions', payload)),
  createTransaction: (id, body) => apiClient.request(actionPath('payments', 'createTransaction', id), {
    method: actionMethod('payments', 'createTransaction'),
    body
  }).then((payload) => normalizeOne('transactions', payload))
}

export const transactionsApi = {
  approve: (id) => apiClient.request(actionPath('transactions', 'approve', id), {
    method: actionMethod('transactions', 'approve')
  }).then((payload) => normalizeOne('transactions', payload)),
  reject: (id) => apiClient.request(actionPath('transactions', 'reject', id), {
    method: actionMethod('transactions', 'reject')
  }).then((payload) => normalizeOne('transactions', payload))
}

export const utilityBillsApi = {
  list: (params) => apiClient.request(listPath('utilityBills', pageParams(params)))
    .then((payload) => normalizeMany('utilityBills', payload)),
  get: (id) => apiClient.request(entityPath('utilityBills', id))
    .then((payload) => normalizeOne('utilityBills', payload)),
  create: (body) => apiClient.request(entityPath('utilityBills'), { method: 'POST', body })
    .then((payload) => normalizeOne('utilityBills', payload)),
  update: (id, body) => apiClient.request(entityPath('utilityBills', id), { method: 'PUT', body })
    .then((payload) => normalizeOne('utilityBills', payload)),
  remove: (id) => apiClient.request(entityPath('utilityBills', id), { method: 'DELETE' }),
  pay: (id) => apiClient.request(actionPath('utilityBills', 'pay', id), {
    method: actionMethod('utilityBills', 'pay')
  }).then((payload) => normalizeOne('utilityBills', payload))
}

// Chỉ đọc danh sách hộ để chọn khi lập hóa đơn thu hộ.
// Dùng chung với phân hệ UC01; khi có hook dùng chung thì chuyển sang hook đó.
export const householdLookupApi = {
  list: () => apiClient.request(listPath('households')).then((payload) => normalizeMany('households', payload))
}

// Cư dân: hộ gắn với tài khoản đang đăng nhập (GET /households/me).
export const householdsMe = () => apiClient.request('/households/me')
