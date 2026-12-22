<template>
  <div class="page">
    <div class="container">
      <div class="head">
        <div>
          <h2>我的发布</h2>
          <p v-if="activeTab === 'posts'">共 {{ total }} 条信息，待审核与已归还的信息不会出现在首页；「我认领的」可查看认领核验进度</p>
          <p v-else>共 {{ claims.length }} 条认领申请，核验结果会通过站内通知告知</p>
        </div>
        <el-button type="primary" @click="router.push('/publish')">＋ 发布新信息</el-button>
      </div>

      <el-tabs v-model="activeTab" class="tabs" @tab-change="onTabChange">
        <el-tab-pane label="我发布的信息" name="posts">
          <div class="toolbar">
            <el-radio-group v-model="status" @change="reload">
              <el-radio-button value="">全部状态</el-radio-button>
              <el-radio-button value="PENDING">待审核</el-radio-button>
              <el-radio-button value="PUBLISHED">已发布</el-radio-button>
              <el-radio-button value="RETURNED">已归还</el-radio-button>
              <el-radio-button value="REJECTED">已下架</el-radio-button>
            </el-radio-group>
          </div>

          <el-table v-loading="loading" :data="list" class="table" stripe>
            <el-table-column label="物品" min-width="240">
              <template #default="{ row }">
                <div class="cell-item">
                  <img v-if="row.imageUrl" :src="row.imageUrl" class="thumb" :alt="row.title" />
                  <div v-else class="thumb empty">无图</div>
                  <div>
                    <div class="title">{{ row.title }}</div>
                    <div class="sub">{{ row.categoryName }} · {{ row.location }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="90">
              <template #default="{ row }">
                <el-tag :type="row.type === 'LOST' ? 'danger' : 'success'" effect="plain">
                  {{ row.type === 'LOST' ? '失物' : '招领' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="审核 / 下架说明" min-width="180">
              <template #default="{ row }">
                <template v-if="row.status === 'REJECTED'">
                  <div class="reason">理由：{{ row.rejectReason || '不符合平台发布规范' }}</div>
                  <div class="sub">修改后重新提交，审核通过才会再展示</div>
                </template>
                <template v-else-if="row.status === 'PENDING'">
                  <span class="sub">等待管理员审核</span>
                </template>
                <template v-else>
                  <span class="sub">{{ row.auditBy ? row.auditBy + ' · ' + (row.auditAt || '').replace('T', ' ').slice(0, 16) : '—' }}</span>
                </template>
              </template>
            </el-table-column>
            <el-table-column label="浏览" width="80">
              <template #default="{ row }">{{ row.viewCount }}</template>
            </el-table-column>
            <el-table-column label="发布时间" width="150">
              <template #default="{ row }">{{ row.createdAt?.replace('T', ' ').slice(0, 16) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="270" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="router.push(`/item/${row.id}`)">查看</el-button>
                <el-button link type="primary" @click="router.push({ path: '/publish', query: { id: row.id } })">
                  {{ row.status === 'REJECTED' ? '修改并重新提交' : '编辑' }}
                </el-button>
                <el-button
                  v-if="row.status === 'PUBLISHED'"
                  link
                  type="success"
                  @click="markReturned(row)"
                >
                  标记归还
                </el-button>
                <el-button link type="danger" @click="remove(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="page"
              background
              layout="prev, pager, next"
              :page-size="size"
              :total="total"
              hide-on-single-page
              @current-change="load"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="我认领的" name="claims">
          <el-table v-loading="claimLoading" :data="claims" class="table" stripe>
            <el-table-column label="物品" min-width="230">
              <template #default="{ row }">
                <div class="cell-item">
                  <img v-if="row.itemImage" :src="row.itemImage" class="thumb" :alt="row.itemTitle" />
                  <div v-else class="thumb empty">无图</div>
                  <div>
                    <div class="title">{{ row.itemTitle }}</div>
                    <div class="sub">{{ row.itemType === 'LOST' ? '失物求助' : '招领信息' }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="我描述的特征" min-width="240">
              <template #default="{ row }">
                <div class="claim-text">{{ row.features }}</div>
                <div class="sub">丢失地点：{{ row.lostPlace || '未填写' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="认领状态" width="110">
              <template #default="{ row }">
                <el-tag :type="claimType(row.status)" effect="light">{{ claimText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="提交时间" width="150">
              <template #default="{ row }">{{ row.createdAt?.replace('T', ' ').slice(0, 16) }}</template>
            </el-table-column>
            <el-table-column label="处理结果" min-width="200">
              <template #default="{ row }">
                <template v-if="row.status === 'PENDING'">
                  <span class="sub">等待发布者核验</span>
                </template>
                <template v-else>
                  <div class="sub">{{ row.handledBy }} · {{ row.handledAt?.replace('T', ' ').slice(0, 16) }}</div>
                  <div v-if="row.rejectReason" class="reason">理由：{{ row.rejectReason }}</div>
                </template>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="router.push(`/item/${row.itemId}`)">查看物品</el-button>
                <el-button v-if="row.status === 'PENDING'" link type="warning" @click="cancelClaim(row)">撤回</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!claimLoading && !claims.length" description="还没有提交过认领申请，在物品详情页可以发起认领" :image-size="80" />
        </el-tab-pane>

        <el-tab-pane label="我收藏的" name="favorites">
          <el-table v-loading="favLoading" :data="favorites" class="table" stripe>
            <el-table-column label="物品" min-width="240">
              <template #default="{ row }">
                <div class="cell-item">
                  <img v-if="row.itemImage" :src="row.itemImage" class="thumb" :alt="row.itemTitle" />
                  <div v-else class="thumb empty">无图</div>
                  <div>
                    <div class="title">{{ row.itemTitle }}</div>
                    <div class="sub">{{ row.location }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="90">
              <template #default="{ row }">
                <el-tag :type="row.itemType === 'LOST' ? 'danger' : 'success'" effect="plain">
                  {{ row.itemType === 'LOST' ? '失物' : '招领' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="当前状态" width="110">
              <template #default="{ row }">
                <el-tag :type="statusType(row.itemStatus)">{{ statusText(row.itemStatus) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="收藏时间" width="150">
              <template #default="{ row }">{{ row.createdAt?.replace('T', ' ').slice(0, 16) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="router.push(`/item/${row.itemId}`)">查看</el-button>
                <el-button link type="warning" @click="unfavorite(row)">取消收藏</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!favLoading && !favorites.length" description="还没有收藏任何信息，在详情页点「收藏」即可关注" :image-size="80" />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { itemApi, claimApi, favoriteApi } from '../api'

const router = useRouter()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(8)
const status = ref('')
const loading = ref(false)
const activeTab = ref('posts')
const claims = ref([])
const claimLoading = ref(false)
const favorites = ref([])
const favLoading = ref(false)

function statusText(s) {
  return { PENDING: '待审核', PUBLISHED: '已发布', RETURNED: '已归还', REJECTED: '已下架' }[s] || s
}

function statusType(s) {
  return { PENDING: 'warning', PUBLISHED: 'primary', RETURNED: 'success', REJECTED: 'danger' }[s] || 'info'
}

function claimText(s) {
  return { PENDING: '待核验', APPROVED: '已通过', REJECTED: '未通过', CANCELED: '已撤回' }[s] || s
}

function claimType(s) {
  return { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger', CANCELED: 'info' }[s] || 'info'
}

async function cancelClaim(row) {
  try {
    await ElMessageBox.confirm(`确认撤回对「${row.itemTitle}」的认领申请？`, '撤回确认', { type: 'warning' })
    await claimApi.cancel(row.id)
    ElMessage.success('已撤回认领申请')
    loadClaims()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '撤回失败')
  }
}

async function load() {
  loading.value = true
  try {
    const data = await itemApi.mine({
      status: status.value || undefined,
      page: page.value,
      size: size.value
    })
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadClaims() {
  claimLoading.value = true
  try {
    claims.value = await claimApi.mine()
  } catch (e) {
    claims.value = []
  } finally {
    claimLoading.value = false
  }
}

async function loadFavorites() {
  favLoading.value = true
  try {
    favorites.value = await favoriteApi.mine()
  } catch (e) {
    favorites.value = []
  } finally {
    favLoading.value = false
  }
}

async function unfavorite(row) {
  try {
    await favoriteApi.toggle(row.itemId)
    ElMessage.success('已取消收藏')
    loadFavorites()
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
  }
}

function onTabChange(name) {
  if (name === 'claims') loadClaims()
  if (name === 'favorites') loadFavorites()
}

function reload() {
  page.value = 1
  load()
}

async function markReturned(row) {
  try {
    await ElMessageBox.confirm('确认该物品已物归原主？', '提示', { type: 'warning' })
    await itemApi.changeStatus(row.id, 'RETURNED')
    ElMessage.success('已标记为已归还')
    load()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '操作失败')
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确认删除「${row.title}」？`, '删除确认', { type: 'warning' })
    await itemApi.remove(row.id)
    ElMessage.success('删除成功')
    load()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

onMounted(load)
</script>

<style scoped>
.head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  margin: 34px 0 4px;
}
.head h2 {
  font-size: 24px;
  margin-bottom: 8px;
  letter-spacing: 0.2px;
}
.head p {
  font-size: 13px;
  color: var(--gray);
  line-height: 1.7;
}
.tabs {
  margin-top: 10px;
}
.tabs :deep(.el-tabs__header) {
  margin-bottom: 18px;
}
.tabs :deep(.el-tabs__nav-wrap::after) {
  height: 1px;
  background: #e9edf5;
}
.tabs :deep(.el-tabs__item) {
  height: 44px;
  font-size: 15px;
  color: #5a6478;
}
.tabs :deep(.el-tabs__item.is-active) {
  color: var(--primary);
  font-weight: 600;
}
.tabs :deep(.el-tabs__active-bar) {
  height: 3px;
  border-radius: 3px;
  background: linear-gradient(90deg, #3f80ff, #2f6ef2);
}
.toolbar {
  margin-bottom: 18px;
}
.table {
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 12px 34px rgba(21, 41, 88, 0.07);
  border: 1px solid rgba(233, 238, 249, 0.9);
  padding: 2px;
}
.cell-item {
  display: flex;
  align-items: center;
  gap: 12px;
}
.thumb {
  width: 56px;
  height: 44px;
  border-radius: 10px;
  object-fit: cover;
  flex: none;
}
.thumb.empty {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #eef1f7;
  color: #aab2c3;
  font-size: 12px;
}
.title {
  font-weight: 600;
  color: #1f2534;
}
.sub {
  font-size: 12.5px;
  color: #98a1b3;
  margin-top: 2px;
}
.claim-text {
  font-size: 13px;
  color: #3b4457;
  line-height: 1.65;
}
.reason {
  font-size: 12.5px;
  color: #d9534f;
}
.pager {
  display: flex;
  justify-content: center;
  padding: 26px 0;
}
@media (max-width: 720px) {
  .head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
