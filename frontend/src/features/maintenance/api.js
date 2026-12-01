import { apiClient } from '../../lib/apiClient'
import { listPath, normalizeMany } from '../../lib/resources'

const createListApi = (resource) => ({
  list: (params) => apiClient.request(listPath(resource, params)).then((payload) => normalizeMany(resource, payload))
})

export const equipmentApi = createListApi('equipment')
export const scheduleApi = createListApi('maintenanceSchedules')
export const taskApi = createListApi('maintenanceTasks')
