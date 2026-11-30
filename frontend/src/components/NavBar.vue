<template>
  <header class="header">
    <div class="header-inner">
      <router-link class="logo" to="/">
        <span class="logo-mark">寻</span>
        <span>校园失物招领</span>
      </router-link>
      <nav class="nav">
        <router-link class="nav-item" to="/" exact-active-class="active">首页</router-link>
        <router-link class="nav-item" to="/?type=FOUND" active-class="">招领信息</router-link>
        <router-link class="nav-item" to="/my" active-class="active">我的发布</router-link>
        <router-link v-if="isAdmin()" class="nav-item" to="/admin" active-class="active">管理后台</router-link>
      </nav>
      <div class="header-right">
        <el-button type="primary" class="publish-btn" @click="goPublish">＋ 发布信息</el-button>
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
                <el-dropdown-item command="my">我的发布（{{ pendingCount }} 条待审核）</el-dropdown-item>
                <el-dropdown-item v-if="isAdmin()" command="admin">管理后台</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-button link type="primary" class="logout-btn" @click="handleCommand('logout')">退出登录</el-button>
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
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userStore, logout, isAdmin } from '../store/user'
import { authApi, itemApi } from '../api'

const router = useRouter()
const route = useRoute()
const pendingCount = ref(0)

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

watch(() => route.fullPath, loadPending)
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
  router.push('/my')
}
</script>

<style scoped>
.header {
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid #eef1f7;
}
.header-inner {
  max-width: 1180px;
  margin: 0 auto;
  height: 66px;
  padding: 0 20px;
  display: flex;
  align-items: center;
  gap: 26px;
}
.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 20px;
  font-weight: 700;
  color: var(--primary);
  letter-spacing: 0.5px;
  white-space: nowrap;
}
.logo-mark {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: linear-gradient(135deg, #3f7bf6, #22b8b0);
  color: #fff;
  font-size: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 10px rgba(47, 110, 242, 0.28);
}
.nav {
  display: flex;
  align-items: center;
  gap: 28px;
  font-size: 15px;
  color: #5a6478;
  margin-left: 10px;
}
.nav-item {
  position: relative;
  padding: 22px 0;
  transition: color 0.2s;
}
.nav-item:hover {
  color: var(--primary);
}
.nav-item.active {
  color: var(--primary);
  font-weight: 600;
}
.nav-item.active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 14px;
  height: 3px;
  border-radius: 3px;
  background: var(--primary);
}
.header-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 12px;
}
.publish-btn {
  border-radius: 8px;
  font-weight: 500;
}
.user-chip {
  cursor: pointer;
  font-size: 14px;
  color: #3b4457;
  background: #f2f5fc;
  padding: 8px 14px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  outline: none;
}
.logout-btn {
  font-size: 14px;
  color: #8a93a6;
}
.logout-btn:hover {
  color: var(--pink);
}
.chip-badge {
  margin-left: 8px;
}
@media (max-width: 860px) {
  .nav {
    display: none;
  }
}
</style>
