import { createRouter, createWebHashHistory } from 'vue-router'
import { userStore, isAdmin } from '../store/user'

const routes = [
  { path: '/', name: 'home', component: () => import('../views/HomeView.vue') },
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { guestOnly: true } },
  { path: '/register', name: 'register', component: () => import('../views/RegisterView.vue'), meta: { guestOnly: true } },
  { path: '/item/:id', name: 'detail', component: () => import('../views/DetailView.vue') },
  { path: '/publish', name: 'publish', component: () => import('../views/PublishView.vue'), meta: { auth: true } },
  { path: '/my', name: 'my', component: () => import('../views/MyPostsView.vue'), meta: { auth: true } },
  { path: '/profile', name: 'profile', component: () => import('../views/ProfileView.vue'), meta: { auth: true } },
  { path: '/admin', name: 'admin', component: () => import('../views/AdminView.vue'), meta: { auth: true, admin: true } },
  // 兜底 404：未知地址给出友好提示，而不是白屏
  { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('../views/NotFoundView.vue') },
  { path: '/:pathMatch(.*)*', name: 'notFound', component: () => import('../views/NotFoundView.vue') }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  if (to.meta.auth && !userStore.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.admin && !isAdmin()) {
    return { path: '/' }
  }
  if (to.meta.guestOnly && userStore.token) {
    return { path: isAdmin() ? '/admin' : '/' }
  }
  // 管理员登录后默认进入管理后台，学生进入首页；管理员从商品管理进入的编辑页（带 id）不拦截
  if (isAdmin() && (to.path === '/' || to.path === '/my' || (to.path === '/publish' && !to.query.id))) {
    return { path: '/admin' }
  }
  return true
})

export default router
