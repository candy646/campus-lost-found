import http from './http'

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  register: (data) => http.post('/auth/register', data),
  me: () => http.get('/auth/me')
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

export const uploadApi = {
  upload: (file) => {
    const form = new FormData()
    form.append('file', file)
    return http.post('/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}
