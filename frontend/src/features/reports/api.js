import { apiClient } from '../../lib/apiClient'
import { actionMethod, actionPath } from '../../lib/resources'

function withQuery(path, params = {}) {
  const query = new URLSearchParams(
    Object.entries(params).filter(([, value]) => value !== undefined && value !== null && value !== '')
  ).toString()
  return query ? `${path}?${query}` : path
}

export const statsApi = {
  overview: () => apiClient.request(actionPath('stats', 'overview'), {
    method: actionMethod('stats', 'overview')
  }),
  revenue: (year) => apiClient.request(withQuery(actionPath('stats', 'revenue'), { year }), {
    method: actionMethod('stats', 'revenue')
  }),
  debts: () => apiClient.request(actionPath('stats', 'debts'), {
    method: actionMethod('stats', 'debts')
  }),
  feedbacks: (params = {}) => apiClient.request(withQuery(actionPath('stats', 'feedbacks'), params), {
    method: actionMethod('stats', 'feedbacks')
  }),
  maintenance: () => apiClient.request(actionPath('stats', 'maintenance'), {
    method: actionMethod('stats', 'maintenance')
  }),
  residents: () => apiClient.request(actionPath('stats', 'residents'), {
    method: actionMethod('stats', 'residents')
  })
}
