import { apiClient } from '../../lib/apiClient'
import { actionPath, listPath, normalizeMany } from '../../lib/resources'

export const householdsApi = {
  list: (params) => apiClient.request(listPath('households', params))
    .then((payload) => normalizeMany('households', payload)),
  me: () => apiClient.request('/households/me'),
  residentsMe: () => apiClient.request(actionPath('households', 'residentsMe')),
  create: (body) => apiClient.request('/households', { method: 'POST', body }),
  update: (id, body) => apiClient.request(`/households/${id}`, { method: 'PUT', body }),
  delete: (id) => apiClient.request(`/households/${id}`, { method: 'DELETE' })
}

export const residentsApi = {
  list: (params) => apiClient.request(listPath('residents', params))
    .then((payload) => normalizeMany('residents', payload)),
  me: () => apiClient.request('/residents/me'),
  create: (body) => apiClient.request('/residents', { method: 'POST', body }),
  update: (id, body) => apiClient.request(`/residents/${id}`, { method: 'PUT', body }),
  delete: (id) => apiClient.request(`/residents/${id}`, { method: 'DELETE' })
}

export const residenceChangesApi = {
  list: (params) => apiClient.request(listPath('residenceChanges', params))
    .then((payload) => normalizeMany('residenceChanges', payload)),
  create: (body) => apiClient.request('/residence-changes', { method: 'POST', body }),
  update: (id, body) => apiClient.request(`/residence-changes/${id}`, { method: 'PUT', body }),
  delete: (id) => apiClient.request(`/residence-changes/${id}`, { method: 'DELETE' })
}
