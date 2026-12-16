// Nhãn dùng chung nằm ở lib/format.js; file này chỉ giữ option cho các form UC03.
import { CATEGORY, PRIORITY } from '../../lib/format'
export { CATEGORY, PRIORITY }

export const FEEDBACK_STATUS = ['NEW', 'IN_PROGRESS', 'RESOLVED', 'REJECTED']

export const categoryOptions = Object.entries(CATEGORY).map(([value, [label]]) => ({ value, label }))
export const priorityOptions = Object.entries(PRIORITY).map(([value, [label]]) => ({ value, label }))
