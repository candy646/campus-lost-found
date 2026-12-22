<template>
  <header class="header">
    <div class="header-inner">
      <router-link class="logo" to="/">
        <span class="logo-mark">寻</span>
        <span>校园失物招领</span>
      </router-link>
      <nav class="nav">
        <template v-if="isAdmin()">
          <router-link class="nav-item" to="/admin" exact-active-class="active">管理后台</router-link>
        </template>
        <template v-else>
          <router-link class="nav-item" to="/" exact-active-class="active">首页</router-link>
          <router-link class="nav-item" to="/?type=FOUND" active-class="">招领信息</router-link>
          <router-link class="nav-item" to="/my" active-class="active">我的发布</router-link>
        </template>
      </nav>
      <div class="header-right">
        <el-button v-if="!isAdmin()" type="primary" class="publish-btn" @click="goPublish">＋ 发布信息</el-button>
        <el-popover
          v-if="userStore.user"
          placement="bottom-end"
          :width="390"
          trigger="click"
          popper-class="notify-popper"
          @show="loadNotifications"
        >
          <template #reference>
            <button class="bell" :class="{ ringing: unread > 0 }" title="站内通知">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M18 16v-5a6 6 0 1 0-12 0v5l-1.5 2h15L18 16z" stroke-linejoin="round" />
                <path d="M10 21h4" stroke-linecap="round" />
              </svg>
              <span v-if="unread > 0" class="bell-badge">{{ unread > 99 ? '99+' : unread }}</span>
            </button>
          </template>
          <div class="notify-panel">
            <div class="notify-head">
              <b>站内通知</b>
              <el-button link type="primary" size="small" @click="readAll">全部标为已读</el-button>
            </div>
            <div v-if="notifications.length" class="notify-list">
              <div
                v-for="n in notifications"
                :key="n.id"
                class="notify-item"
                :class="{ unread: !n.read }"
                @click="openNotification(n)"
              >
                <div class="notify-title">
                  <span v-if="!n.read" class="unread-dot"></span>{{ n.title }}
                </div>
                <div class="notify-content">{{ n.content }}</div>
                <div class="notify-time">{{ prettyTime(n.createdAt) }}</div>
              </div>
            </div>
            <div v-else class="notify-empty">暂无通知，审核与认领结果都会出现在这里</div>
          </div>
        </el-popover>
        <template v-if="userStore.user">
          <el-dropdown @command="handleCommand">
            <span class="user-chip">
              {{ userStore.user.nickname || userStore.user.username }}
              <el-tag v-if="isAdmin()" size="small" type="danger" effect="dark" style="margin-left: 6px">管理员</el-tag>
              <el-badge
                v-if="pendingCount > 0"
                :value="pendingCount"
                type="warning"
                class="chip-badge"
              />
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item v-if="!isAdmin()" command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item v-if="!isAdmin()" command="my">我的发布（{{ pendingCount }} 条待审核）</el-dropdown-item>
                <el-dropdown-item v-if="isAdmin()" command="admin">管理后台</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <el-button link type="primary" @click="router.push('/login')">登录</el-button>
          <el-button link @click="router.push('/register')">注册</el-button>
        </template>
      </div>
    </div>
  </header>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userStore, logout, isAdmin } from '../store/user'
import { authApi, itemApi, notifyApi } from '../api'

const router = useRouter()
const route = useRoute()
const pendingCount = ref(0)
let timer = null

/* ---------------- 站内通知 ---------------- */
const unread = ref(0)
const notifications = ref([])

function prettyTime(value) {
  if (!value) return ''
  return value.replace('T', ' ').slice(5, 16)
}

async function loadUnread() {
  if (!userStore.token) {
    unread.value = 0
    notifications.value = []
    return
  }
  try {
    const data = await notifyApi.unreadCount()
    unread.value = data.count
  } catch (e) {
    unread.value = 0
  }
}

async function loadNotifications() {
  if (!userStore.token) return
  try {
    const data = await notifyApi.page({ page: 1, size: 10 })
    notifications.value = data.list
    unread.value = data.list.filter((n) => !n.read).length || unread.value
    await loadUnread()
  } catch (e) {
    notifications.value = []
  }
}

async function openNotification(n) {
  try {
    if (!n.read) {
      await notifyApi.markRead(n.id)
      n.read = true
      unread.value = Math.max(unread.value - 1, 0)
    }
  } catch (e) {
    /* 已读失败不阻断跳转 */
  }
  if (n.link) router.push(n.link)
}

async function readAll() {
  try {
    await notifyApi.markAllRead()
    notifications.value = notifications.value.map((n) => ({ ...n, read: true }))
    unread.value = 0
    ElMessage.success('已将全部通知标为已读')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

// 用后端身份校正本地缓存的角色，避免旧缓存导致管理员看不到“管理后台”
async function syncUser() {
  if (!userStore.token) return
  try {
    const me = await authApi.me()
    if (me) {
      userStore.user = me
      localStorage.setItem('user', JSON.stringify(me))
    }
  } catch (e) {
    /* 忽略：token 失效时由请求拦截器统一处理 */
  }
}

onMounted(() => {
  syncUser()
  loadPending()
  loadUnread()
  // 每分钟拉一次未读数，审核、认领结果不必刷新页面也能看到
  timer = window.setInterval(loadUnread, 60000)
})

async function loadPending() {
  if (!userStore.token) {
    pendingCount.value = 0
    return
  }
  try {
    const data = await itemApi.mine({ status: 'PENDING', page: 1, size: 1 })
    pendingCount.value = data.total
  } catch (e) {
    pendingCount.value = 0
  }
}

watch(() => route.fullPath, () => {
  loadPending()
  loadUnread()
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})
function goPublish() {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: '/publish' } })
    return
  }
  router.push('/publish')
}

function handleCommand(command) {
  if (command === 'logout') {
    logout()
    pendingCount.value = 0
    ElMessage.success('已退出登录')
    router.push('/')
    return
  }
  if (command === 'admin') {
    router.push('/admin')
    return
  }
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  router.push('/my')
}
</script>

<style scoped>
.header {
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: saturate(180%) blur(14px);
  border-bottom: 1px solid rgba(228, 234, 246, 0.9);
}
.header-inner {
  max-width: 1180px;
  margin: 0 auto;
  height: 68px;
  padding: 0 20px;
  display: flex;
  align-items: center;
  gap: 18px;
}
.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 17px;
  font-weight: 800;
  color: var(--text);
  letter-spacing: 0.4px;
  white-space: nowrap;
}
.logo-mark {
  width: 36px;
  height: 36px;
  border-radius: 11px;
  background: linear-gradient(135deg, #4d8bff, #2f6ef2);
  color: #fff;
  font-size: 17px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 16px rgba(47, 110, 242, 0.35);
}
.nav {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14.5px;
  color: #5a6478;
  margin-left: 8px;
}
.nav-item {
  position: relative;
  padding: 8px 14px;
  border-radius: 10px;
  transition: all 0.18s;
}
.nav-item:hover {
  color: var(--primary);
  background: #f2f6ff;
}
.nav-item.active {
  color: var(--primary);
  font-weight: 600;
  background: #eef4ff;
}
.header-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}
.publish-btn {
  border-radius: 11px;
  height: 38px;
  padding: 0 18px;
  font-weight: 600;
}
.user-chip {
  cursor: pointer;
  font-size: 13.5px;
  color: #3b4457;
  background: #f4f7fd;
  border: 1px solid #eaeffa;
  padding: 7px 13px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  outline: none;
  transition: all 0.18s;
}
.user-chip:hover {
  background: #eef4ff;
  border-color: #d9e4fb;
}
.logout-btn {
  font-size: 13.5px;
  color: #8a93a6;
}
.logout-btn:hover {
  color: var(--pink);
}
.chip-badge {
  margin-left: 8px;
}
.bell {
  position: relative;
  width: 38px;
  height: 38px;
  border-radius: 11px;
  border: 1px solid #eaeffa;
  background: #fff;
  color: #5a6478;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.18s;
}
.bell:hover {
  color: var(--primary);
  border-color: #cddbfa;
}
.bell.ringing {
  color: var(--primary);
  border-color: #cddbfa;
  background: #f5f9ff;
}
.bell-badge {
  position: absolute;
  top: -6px;
  right: -6px;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: #f56c6c;
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
  box-shadow: 0 2px 6px rgba(245, 108, 108, 0.4);
}
@media (max-width: 860px) {
  .nav {
    display: none;
  }
}
</style>

<style>
/* 通知弹层被 teleport 到 body，需用全局样式 */
.notify-popper {
  padding: 0 !important;
  border-radius: 14px !important;
  box-shadow: 0 18px 44px rgba(21, 41, 88, 0.14) !important;
}
.notify-panel {
  max-height: 420px;
  display: flex;
  flex-direction: column;
}
.notify-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid #f0f3f9;
  font-size: 14px;
  color: #2b3448;
  background: #f8faff;
}
.notify-list {
  overflow-y: auto;
  max-height: 360px;
}
.notify-item {
  padding: 12px 16px;
  border-bottom: 1px solid #f5f7fb;
  cursor: pointer;
  transition: background 0.2s;
}
.notify-item:hover {
  background: #f7faff;
}
.notify-item.unread {
  background: #f4f8ff;
}
.notify-title {
  font-size: 13.5px;
  font-weight: 600;
  color: #2b3448;
  display: flex;
  align-items: center;
  gap: 6px;
}
.unread-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #f56c6c;
  flex: none;
}
.notify-content {
  margin-top: 4px;
  font-size: 12.5px;
  color: #6b7488;
  line-height: 1.6;
}
.notify-time {
  margin-top: 4px;
  font-size: 11.5px;
  color: #a2aabc;
}
.notify-empty {
  padding: 28px 16px;
  text-align: center;
  font-size: 12.5px;
  color: #a2aabc;
}
</style>
