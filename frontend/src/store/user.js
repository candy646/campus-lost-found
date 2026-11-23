import { reactive } from 'vue'

const savedUser = localStorage.getItem('user')

export const userStore = reactive({
  token: localStorage.getItem('token') || '',
  user: savedUser ? JSON.parse(savedUser) : null
})

export function setLogin(auth) {
  userStore.token = auth.token
  userStore.user = auth.user
  localStorage.setItem('token', auth.token)
  localStorage.setItem('user', JSON.stringify(auth.user))
}

export function logout() {
  userStore.token = ''
  userStore.user = null
  localStorage.removeItem('token')
  localStorage.removeItem('user')
}

export function isAdmin() {
  return userStore.user?.role === 'ADMIN'
}
