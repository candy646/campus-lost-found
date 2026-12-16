<template>
  <div v-if="item" class="page">
    <div class="container">
      <el-breadcrumb separator="/" class="crumb">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item>{{ item.type === 'LOST' ? '失物信息' : '招领信息' }}</el-breadcrumb-item>
        <el-breadcrumb-item>{{ item.title }}</el-breadcrumb-item>
      </el-breadcrumb>

      <div class="detail">
        <div class="media">
          <img v-if="item.imageUrl" :src="item.imageUrl" :alt="item.title" />
          <div v-else class="no-img">暂无图片</div>
        </div>

        <div class="info">
          <div class="tags">
            <el-tag :type="item.type === 'LOST' ? 'danger' : 'success'" effect="dark" round>
              {{ item.type === 'LOST' ? '失物求助' : '招领信息' }}
            </el-tag>
            <el-tag :type="statusType(item.status)" round>{{ statusText(item.status) }}</el-tag>
            <span class="views">浏览 {{ item.viewCount }} 次</span>
          </div>
          <h1>{{ item.title }}</h1>

          <div class="meta">
            <div class="meta-row"><span class="key">物品分类</span><span>{{ item.categoryName }}</span></div>
            <div class="meta-row"><span class="key">地点</span><span>{{ item.location }}</span></div>
            <div class="meta-row"><span class="key">发生时间</span><span>{{ pretty(item.happenTime) }}</span></div>
            <div class="meta-row"><span class="key">发布时间</span><span>{{ pretty(item.createdAt) }}</span></div>
            <div class="meta-row"><span class="key">发布人</span><span>{{ item.nickname }}</span></div>
            <div class="meta-row">
              <span class="key">联系电话</span>
              <a v-if="item.contact" class="tel" :href="'tel:' + item.contact">{{ item.contact }}</a>
              <span v-else class="muted">未填写</span>
            </div>
          </div>

          <p class="desc">{{ item.description }}</p>

          <div class="actions">
            <el-button type="primary" size="large" @click="focusMessage">联系发布者 / 留言</el-button>
            <el-button
              v-if="isOwner && item.status === 'PUBLISHED'"
              type="success"
              size="large"
              @click="changeStatus('RETURNED')"
            >
              标记为已归还
            </el-button>
            <template v-if="isOwner">
              <el-button size="large" @click="router.push({ path: '/publish', query: { id: item.id } })">编辑</el-button>
              <el-button size="large" type="danger" plain @click="removeItem">删除</el-button>
            </template>
          </div>
        </div>
      </div>

      <div ref="messageBox" class="messages">
        <h3>
          留言区（{{ messages.length }} 条）
          <span class="msg-tip">有人知道线索或需要核实物品特征，都可以在这里留言，所有人都能看到</span>
        </h3>
        <div v-if="messages.length" class="message-list">
          <div v-for="msg in messages" :key="msg.id" class="message">
            <div class="avatar">{{ (msg.nickname || '匿').slice(0, 1) }}</div>
            <div class="message-body">
              <div class="message-head">
                <span class="name">{{ msg.nickname }}</span>
                <span class="head-right">
                  <span class="time">{{ pretty(msg.createdAt) }}</span>
                  <span v-if="canDeleteMessage(msg)" class="msg-del" @click="removeMessage(msg)">删除</span>
                </span>
              </div>
              <p>{{ msg.content }}</p>
            </div>
          </div>
        </div>
        <el-empty v-else description="还没有留言，登录后可以留言联系发布者" :image-size="70" />

        <div v-if="userStore.token" class="message-form">
          <el-input v-model="content" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="说明物品特征，方便核实身份…" />
          <el-button type="primary" :loading="sending" @click="sendMessage">发送留言</el-button>
        </div>
        <div v-else class="login-tip">
          <router-link to="/login">登录</router-link> 后可以留言联系发布者
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { itemApi } from '../api'
import { userStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const item = ref(null)
const messages = ref([])
const content = ref('')
const sending = ref(false)
const messageBox = ref(null)

const isOwner = computed(() => item.value && userStore.user && item.value.userId === userStore.user.id)

function canDeleteMessage(msg) {
  const u = userStore.user
  if (!u) return false
  return msg.userId === u.id || u.role === 'ADMIN'
}

async function removeMessage(msg) {
  try {
    await ElMessageBox.confirm('确认删除这条留言？删除后不可恢复。', '删除留言', { type: 'warning' })
    await itemApi.removeMessage(item.value.id, msg.id)
    messages.value = await itemApi.messages(item.value.id)
    ElMessage.success('留言已删除')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

function statusText(status) {
  return { PENDING: '待审核', PUBLISHED: '已发布', RETURNED: '已归还', REJECTED: '已驳回' }[status] || status
}

function statusType(status) {
  return { PENDING: 'warning', PUBLISHED: 'primary', RETURNED: 'success', REJECTED: 'danger' }[status] || 'info'
}

function pretty(value) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 16)
}

async function load() {
  item.value = await itemApi.detail(route.params.id)
  messages.value = await itemApi.messages(route.params.id)
}

function focusMessage() {
  messageBox.value?.scrollIntoView({ behavior: 'smooth' })
}

async function sendMessage() {
  if (!content.value.trim()) {
    ElMessage.warning('请先填写留言内容')
    return
  }
  sending.value = true
  try {
    await itemApi.addMessage(item.value.id, content.value.trim())
    content.value = ''
    messages.value = await itemApi.messages(item.value.id)
    ElMessage.success('留言成功')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    sending.value = false
  }
}

async function changeStatus(status) {
  try {
    await ElMessageBox.confirm('确认已物归原主？确认后信息将标记为已归还。', '提示', { type: 'warning' })
    item.value = await itemApi.changeStatus(item.value.id, status)
    ElMessage.success('已标记为已归还')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '操作失败')
  }
}

async function removeItem() {
  try {
    await ElMessageBox.confirm('确认删除这条信息？删除后不可恢复。', '删除确认', { type: 'warning' })
    await itemApi.remove(item.value.id)
    ElMessage.success('删除成功')
    router.push('/my')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

onMounted(load)
</script>

<style scoped>
.crumb {
  margin: 24px 0 18px;
}
.detail {
  display: flex;
  gap: 28px;
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 10px 30px rgba(28, 45, 90, 0.08);
}
.media {
  width: 420px;
  height: 320px;
  border-radius: 12px;
  overflow: hidden;
  flex: none;
  background: #eef1f7;
}
.media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.no-img {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #aab2c3;
}
.info {
  flex: 1;
  min-width: 0;
}
.tags {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}
.views {
  margin-left: auto;
  font-size: 12.5px;
  color: #98a1b3;
}
.info h1 {
  font-size: 26px;
  margin-bottom: 16px;
}
.meta {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px 20px;
  font-size: 14px;
  color: #3b4457;
  background: #f7f9fd;
  border-radius: 10px;
  padding: 14px 16px;
}
.meta-row {
  display: flex;
  gap: 10px;
}
.key {
  color: #98a1b3;
  flex: none;
}
.desc {
  margin: 16px 0 20px;
  font-size: 14.5px;
  line-height: 1.85;
  color: #4a5364;
}
.actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.messages {
  margin-top: 24px;
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 10px 30px rgba(28, 45, 90, 0.08);
}
.messages h3 {
  font-size: 17px;
  margin-bottom: 16px;
  display: flex;
  align-items: baseline;
  gap: 10px;
  flex-wrap: wrap;
}
.msg-tip {
  font-size: 12.5px;
  font-weight: 400;
  color: #98a1b3;
}
.tel {
  color: var(--primary);
  font-weight: 600;
  text-decoration: none;
}
.muted {
  color: #98a1b3;
}
.message {
  display: flex;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px dashed var(--line);
}
.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: #e8eefc;
  color: var(--primary);
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.message-body {
  flex: 1;
}
.message-head {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 4px;
}
.name {
  font-weight: 600;
  color: #3b4457;
}
.time {
  color: #98a1b3;
}
.head-right {
  display: inline-flex;
  align-items: center;
  gap: 12px;
}
.msg-del {
  color: var(--pink);
  cursor: pointer;
  font-size: 12.5px;
}
.msg-del:hover {
  text-decoration: underline;
}
.message-body p {
  font-size: 14px;
  color: #4a5364;
  line-height: 1.7;
}
.message-form {
  margin-top: 18px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  align-items: flex-end;
}
.login-tip {
  margin-top: 16px;
  text-align: center;
  font-size: 14px;
  color: var(--gray);
}
.login-tip a {
  color: var(--primary);
}
@media (max-width: 860px) {
  .detail {
    flex-direction: column;
  }
  .media {
    width: 100%;
    height: 240px;
  }
  .meta {
    grid-template-columns: 1fr;
  }
}
</style>
