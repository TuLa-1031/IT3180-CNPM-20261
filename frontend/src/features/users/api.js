import { apiClient } from '../../lib/apiClient'
import { actionMethod, actionPath, entityPath, listPath, normalizeMany, normalizeOne } from '../../lib/resources'

export const usersApi = {
  list: () => apiClient.request(listPath('users')).then((payload) => normalizeMany('users', payload)),
  create: (body) => apiClient.request(entityPath('users'), { method: 'POST', body })
    .then((payload) => normalizeOne('users', payload)),
  update: (id, body) => apiClient.request(entityPath('users', id), { method: 'PUT', body })
    .then((payload) => normalizeOne('users', payload)),
  setStatus: (id, status) => apiClient.request(actionPath('users', 'status', id), {
    method: actionMethod('users', 'status'),
    body: { status }
  }).then((payload) => normalizeOne('users', payload))
}
