import { apiClient } from '../../lib/apiClient'
import { actionMethod, actionPath, listPath, normalizeMany } from '../../lib/resources'

export const notificationsApi = {
  list: () => apiClient.request(listPath('notifications'))
    .then((payload) => normalizeMany('notifications', payload)),
  read: (id) => apiClient.request(actionPath('notifications', 'read', id), {
    method: actionMethod('notifications', 'read')
  }),
  readAll: () => apiClient.request(actionPath('notifications', 'readAll'), {
    method: actionMethod('notifications', 'readAll')
  })
}
