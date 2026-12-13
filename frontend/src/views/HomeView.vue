<template>
  <div class="page">
    <section class="hero">
      <div class="hero-inner">
        <h1>丢了东西别着急，这里帮你找</h1>
        <p>汇集全校失物与招领信息，让每一件物品都能回到主人身边</p>
        <div class="search-box">
          <input v-model="keyword" type="text" placeholder="搜索物品名称，如：校园卡、雨伞、蓝牙耳机…" @keyup.enter="doSearch" />
          <el-button type="primary" class="search-btn" @click="doSearch">搜索</el-button>
        </div>
      </div>
    </section>

    <div class="container">
      <el-alert
        v-if="pendingCount > 0"
        class="pending-alert"
        type="warning"
        show-icon
        :closable="false"
        :title="`你有 ${pendingCount} 条信息待管理员审核，审核通过后才会显示在首页`"
      >
        <el-button link type="primary" @click="router.push('/my')">去我的发布查看</el-button>
      </el-alert>

      <div class="stats">
        <div class="stat-card">
          <div class="stat-num">{{ stats.total }}</div>
          <span class="stat-label">信息总数</span>
        </div>
        <div class="stat-card">
          <div class="stat-num">{{ stats.lostCount }}</div>
          <span class="stat-label">失物求助</span>
        </div>
        <div class="stat-card">
          <div class="stat-num teal">{{ stats.foundCount }}</div>
          <span class="stat-label">招领信息</span>
        </div>
        <div class="stat-card">
          <div class="stat-num">{{ stats.returnedCount }}</div>
          <span class="stat-label">已物归原主</span>
        </div>
      </div>

      <div class="filters">
        <div class="tabs">
          <button
            v-for="tab in typeTabs"
            :key="tab.value"
            class="tab"
            :class="{ active: type === tab.value }"
            @click="changeType(tab.value)"
          >
            {{ tab.label }}
          </button>
        </div>
        <div class="chips">
          <button class="chip" :class="{ active: categoryId === null }" @click="changeCategory(null)">全部类型</button>
          <button
            v-for="cat in categories"
            :key="cat.id"
            class="chip"
            :class="{ active: categoryId === cat.id }"
            @click="changeCategory(cat.id)"
          >
            {{ cat.name }}
          </button>
        </div>
      </div>

      <div v-loading="loading" class="list-wrap">
        <div v-if="list.length" class="grid">
          <ItemCard v-for="item in list" :key="item.id" :item="item" />
        </div>
        <el-empty v-else-if="!loading" description="暂时没有匹配的信息，换个关键词试试吧" />
      </div>

      <div class="pager">
        <el-pagination
          v-model:current-page="page"
          background
          layout="prev, pager, next"
          :page-size="size"
          :total="total"
          hide-on-single-page
          @current-change="loadItems"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ItemCard from '../components/ItemCard.vue'
import { categoryApi, itemApi, statsApi } from '../api'
import { userStore } from '../store/user'

const route = useRoute()
const router = useRouter()

const typeTabs = [
  { label: '全部', value: '' },
  { label: '失物', value: 'LOST' },
  { label: '招领', value: 'FOUND' }
]

const list = ref([])
const categories = ref([])
const loading = ref(false)
const keyword = ref('')
const categoryId = ref(null)
const type = ref('')
const page = ref(1)
const size = ref(8)
const total = ref(0)
const pendingCount = ref(0)

const stats = reactive({
  total: 0,
  lostCount: 0,
  foundCount: 0,
  returnedCount: 0
})

async function loadItems() {
  loading.value = true
  try {
    const data = await itemApi.page({
      type: type.value || undefined,
      categoryId: categoryId.value || undefined,
      status: 'PUBLISHED',
      keyword: keyword.value || undefined,
      page: page.value,
      size: size.value
    })
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  const data = await statsApi.overview()
  Object.assign(stats, {
    total: data.total,
    lostCount: data.lostCount,
    foundCount: data.foundCount,
    returnedCount: data.returnedCount
  })
}

async function loadPending() {
  if (!userStore.token) return
  try {
    const data = await itemApi.mine({ status: 'PENDING', page: 1, size: 1 })
    pendingCount.value = data.total
  } catch (e) {
    pendingCount.value = 0
  }
}

function doSearch() {
  page.value = 1
  loadItems()
}

function changeType(value) {
  type.value = value
  page.value = 1
  router.replace({ path: '/', query: value ? { type: value } : {} })
  loadItems()
}

function changeCategory(id) {
  categoryId.value = id
  page.value = 1
  loadItems()
}

watch(
  () => route.query.type,
  (value) => {
    type.value = value || ''
    page.value = 1
    loadItems()
  }
)

onMounted(async () => {
  type.value = route.query.type || ''
  categories.value = await categoryApi.list()
  loadItems()
  loadStats()
  loadPending()
})
</script>

<style scoped>
.pending-alert {
  margin-top: 20px;
  border-radius: 10px;
}
.pending-alert :deep(.el-alert__title) {
  white-space: normal;
  line-height: 1.6;
}
.hero {
  position: relative;
  background: linear-gradient(115deg, #3b70f5 0%, #3d7df0 45%, #22c4c9 100%);
  padding: 62px 20px 96px;
  overflow: hidden;
}
.hero::before,
.hero::after {
  content: '';
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
}
.hero::before {
  width: 420px;
  height: 420px;
  left: -120px;
  top: -180px;
}
.hero::after {
  width: 320px;
  height: 320px;
  right: -80px;
  bottom: -160px;
}
.hero-inner {
  position: relative;
  max-width: 900px;
  margin: 0 auto;
  text-align: center;
  color: #fff;
}
.hero h1 {
  font-size: 40px;
  font-weight: 800;
  letter-spacing: 1px;
  text-shadow: 0 4px 18px rgba(16, 44, 120, 0.22);
}
.hero p {
  margin-top: 14px;
  font-size: 15px;
  color: rgba(255, 255, 255, 0.9);
}
.search-box {
  margin: 30px auto 0;
  max-width: 760px;
  background: #fff;
  border-radius: 10px;
  padding: 6px;
  display: flex;
  box-shadow: 0 12px 30px rgba(16, 44, 120, 0.18);
}
.search-box input {
  flex: 1;
  border: none;
  outline: none;
  font-size: 15px;
  padding: 0 18px;
  color: var(--text);
  background: transparent;
}
.search-btn {
  padding: 12px 40px;
  font-size: 16px;
  border-radius: 7px;
}
.stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 22px;
  margin-top: -52px;
  position: relative;
  z-index: 5;
}
.stat-card {
  background: #fff;
  border-radius: 14px;
  padding: 24px 18px;
  text-align: center;
  box-shadow: 0 8px 24px rgba(28, 45, 90, 0.08);
}
.stat-num {
  font-size: 32px;
  font-weight: 800;
  color: var(--primary);
  line-height: 1;
}
.stat-num.teal {
  color: var(--teal);
}
.stat-label {
  display: block;
  margin-top: 10px;
  font-size: 14px;
  color: var(--gray);
}
.filters {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin: 40px 0 22px;
}
.tabs {
  display: flex;
  background: #fff;
  border-radius: 9px;
  padding: 4px;
  box-shadow: 0 4px 14px rgba(28, 45, 90, 0.06);
}
.tab {
  background: transparent;
  border: none;
  color: #5a6478;
  font-size: 15px;
  padding: 9px 26px;
  border-radius: 7px;
  cursor: pointer;
  transition: all 0.2s;
}
.tab.active {
  background: var(--primary);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 4px 10px rgba(47, 110, 242, 0.28);
}
.chips {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.chip {
  background: #fff;
  color: #5a6478;
  font-size: 14px;
  padding: 8px 18px;
  border-radius: 999px;
  border: 1px solid #e6eaf3;
  cursor: pointer;
  transition: all 0.2s;
}
.chip:hover {
  border-color: #c3d3f5;
  color: var(--primary);
}
.chip.active {
  background: var(--primary);
  border-color: var(--primary);
  color: #fff;
  font-weight: 500;
}
.list-wrap {
  min-height: 220px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 22px;
}
.pager {
  display: flex;
  justify-content: center;
  padding: 28px 0 10px;
}
@media (max-width: 1024px) {
  .grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .stats {
    grid-template-columns: repeat(2, 1fr);
  }
  .hero h1 {
    font-size: 32px;
  }
}
@media (max-width: 720px) {
  .grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .hero h1 {
    font-size: 26px;
  }
  .search-box {
    flex-direction: column;
    gap: 6px;
  }
}
@media (max-width: 520px) {
  .grid {
    grid-template-columns: 1fr;
  }
}
</style>
