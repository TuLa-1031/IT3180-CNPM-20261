import { apiClient } from '../../lib/apiClient'
import { actionPath, actionMethod, entityPath, listPath, normalizeMany, normalizeOne } from '../../lib/resources'

const RESOURCE = 'feedbacks'

export const feedbacksApi = {
  list: (params) => apiClient.request(listPath(RESOURCE, params)).then((payload) => normalizeMany(RESOURCE, payload)),
  get: (id) => apiClient.request(entityPath(RESOURCE, id)).then((payload) => normalizeOne(RESOURCE, payload)),
  create: (body) => apiClient.request(entityPath(RESOURCE), { method: 'POST', body })
    .then((payload) => normalizeOne(RESOURCE, payload)),
  action: (action, id, body) => apiClient.request(actionPath(RESOURCE, action, id), {
    method: actionMethod(RESOURCE, action),
    body
  }).then((payload) => normalizeOne(RESOURCE, payload)),
  merge: (body) => apiClient.request(actionPath(RESOURCE, 'merge'), { method: actionMethod(RESOURCE, 'merge'), body })
    .then((payload) => normalizeOne(RESOURCE, payload)),
  stats: ({ year, quarter }) => apiClient.request(`${actionPath('stats', 'feedbacks')}?${new URLSearchParams({ year, quarter })}`),
  // Danh sách hộ để chọn khi nhân viên gửi thay (dùng lib, không import chéo feature).
  households: () => apiClient.request(listPath('households')).then((payload) => normalizeMany('households', payload))
}
