import http from './http'

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  register: (data) => http.post('/auth/register', data),
  me: () => http.get('/auth/me'),
  profile: () => http.get('/auth/profile'),
  updateProfile: (data) => http.put('/auth/profile', data),
  changePassword: (data) => http.put('/auth/password', data)
}

export const categoryApi = {
  list: () => http.get('/categories')
}

export const itemApi = {
  page: (params) => http.get('/items', { params }),
  mine: (params) => http.get('/items/mine', { params }),
  detail: (id) => http.get(`/items/${id}`),
  create: (data) => http.post('/items', data),
  update: (id, data) => http.put(`/items/${id}`, data),
  remove: (id) => http.delete(`/items/${id}`),
  changeStatus: (id, status) => http.patch(`/items/${id}/status`, { status }),
  messages: (id) => http.get(`/items/${id}/messages`),
  addMessage: (id, content) => http.post(`/items/${id}/messages`, { content }),
  removeMessage: (id, messageId) => http.delete(`/items/${id}/messages/${messageId}`)
}

export const statsApi = {
  overview: () => http.get('/stats/overview')
}

// 认领申请与凭证核验
export const claimApi = {
  apply: (itemId, data) => http.post(`/items/${itemId}/claims`, data),
  listByItem: (itemId) => http.get(`/items/${itemId}/claims`),
  mine: () => http.get('/claims/mine'),
  myClaim: (itemId) => http.get(`/items/${itemId}/claims/mine`),
  review: (id, status, reason) => http.patch(`/claims/${id}/review`, { status, reason }),
  cancel: (id) => http.patch(`/claims/${id}/cancel`)
}

// 收藏（关注）
export const favoriteApi = {
  state: (itemId) => http.get(`/items/${itemId}/favorite`),
  toggle: (itemId) => http.post(`/items/${itemId}/favorite`),
  mine: () => http.get('/favorites/mine')
}

// 违规举报
export const reportApi = {
  create: (itemId, reason) => http.post(`/items/${itemId}/reports`, { reason })
}

// 站内通知
export const notifyApi = {
  page: (params) => http.get('/notifications', { params }),
  unreadCount: () => http.get('/notifications/unread-count'),
  markRead: (id) => http.patch(`/notifications/${id}/read`),
  markAllRead: () => http.patch('/notifications/read-all')
}

export const uploadApi = {
  upload: (file) => {
    const form = new FormData()
    form.append('file', file)
    return http.post('/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}

// 管理后台：信息审核与全量管理、留言审核、用户管理
export const adminApi = {
  messages: (params) => http.get('/admin/messages', { params }),
  reviewMessage: (id, status, reason) => http.patch(`/admin/messages/${id}/status`, { status, reason }),
  items: (params) => http.get('/admin/items', { params }),
  auditItem: (id, status, reason) => http.patch(`/admin/items/${id}/status`, { status, reason }),
  removeItem: (id) => http.delete(`/admin/items/${id}`),
  users: (params) => http.get('/admin/users', { params }),
  setUserEnabled: (id, enabled) => http.patch(`/admin/users/${id}/enabled`, { enabled }),
  resetUserPassword: (id) => http.patch(`/admin/users/${id}/password`),
  reports: (params) => http.get('/admin/reports', { params }),
  reportPendingCount: () => http.get('/admin/reports/pending-count'),
  handleReport: (id, action, note) => http.patch(`/admin/reports/${id}`, { action, note }),
  cleanupExpired: () => http.post('/admin/items/cleanup'),
  deleteMessage: (id) => http.delete(`/admin/messages/${id}`),
  ledger: (id, data) => http.patch(`/admin/items/${id}/ledger`, data),
  registerReturn: (id, note) => http.patch(`/admin/items/${id}/return`, { note }),
  claims: (params) => http.get('/admin/claims', { params }),
  statsExtra: () => http.get('/admin/stats/extra')
}
