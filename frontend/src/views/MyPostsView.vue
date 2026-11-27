<template>
  <div class="page">
    <div class="container">
      <div class="head">
        <div>
          <h2>我的发布</h2>
          <p>共 {{ total }} 条信息，待审核与已归还的信息不会出现在首页</p>
        </div>
        <el-button type="primary" @click="router.push('/publish')">＋ 发布新信息</el-button>
      </div>

      <div class="toolbar">
        <el-radio-group v-model="status" @change="reload">
          <el-radio-button value="">全部状态</el-radio-button>
          <el-radio-button value="PENDING">待审核</el-radio-button>
          <el-radio-button value="PUBLISHED">已发布</el-radio-button>
          <el-radio-button value="RETURNED">已归还</el-radio-button>
          <el-radio-button value="REJECTED">已驳回</el-radio-button>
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
        <el-table-column label="浏览" width="80">
          <template #default="{ row }">{{ row.viewCount }}</template>
        </el-table-column>
        <el-table-column label="发布时间" width="150">
          <template #default="{ row }">{{ row.createdAt?.replace('T', ' ').slice(0, 16) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/item/${row.id}`)">查看</el-button>
            <el-button link type="primary" @click="router.push({ path: '/publish', query: { id: row.id } })">编辑</el-button>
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
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { itemApi } from '../api'

const router = useRouter()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(8)
const status = ref('')
const loading = ref(false)

function statusText(s) {
  return { PENDING: '待审核', PUBLISHED: '已发布', RETURNED: '已归还', REJECTED: '已驳回' }[s] || s
}

function statusType(s) {
  return { PENDING: 'warning', PUBLISHED: 'primary', RETURNED: 'success', REJECTED: 'danger' }[s] || 'info'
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
  margin: 30px 0 18px;
}
.head h2 {
  font-size: 24px;
  margin-bottom: 6px;
}
.head p {
  font-size: 13.5px;
  color: var(--gray);
}
.toolbar {
  margin-bottom: 16px;
}
.table {
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(28, 45, 90, 0.07);
}
.cell-item {
  display: flex;
  align-items: center;
  gap: 12px;
}
.thumb {
  width: 56px;
  height: 44px;
  border-radius: 8px;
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
.pager {
  display: flex;
  justify-content: center;
  padding: 24px 0;
}
</style>
