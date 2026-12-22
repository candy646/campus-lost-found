<template>
  <div class="page">
    <section class="hero">
      <span class="glow g1"></span>
      <span class="glow g2"></span>
      <div class="hero-inner">
        <span class="eyebrow"><i></i>滇池学院 · 校园失物招领平台</span>
        <h1>丢了东西别着急<br />这里帮你找回来</h1>
        <p>汇集全校失物与招领信息，在线认领、凭证核验、站内通知全程可追踪</p>
        <div class="search-box">
          <span class="search-ico">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="11" cy="11" r="6.5" />
              <path d="M16 16l4.5 4.5" stroke-linecap="round" />
            </svg>
          </span>
          <input v-model="keyword" type="text" placeholder="搜索物品名称，如：蓝牙耳机、雨伞、充电宝…" @keyup.enter="doSearch" />
          <el-button type="primary" class="search-btn" @click="doSearch">搜索</el-button>
        </div>
        <div class="hero-meta">
          已帮助 <b>{{ stats.returnedCount }}</b> 件物品回到主人身边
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

      <div class="stats" :class="{ 'stats-offset': pendingCount === 0 }">
        <div class="stat-card">
          <span class="stat-label">信息总数</span>
          <span class="stat-num">{{ stats.total }}</span>
          <span class="stat-foot">全部已通过审核</span>
        </div>
        <div class="stat-card lost">
          <span class="stat-label">失物求助</span>
          <span class="stat-num">{{ stats.lostCount }}</span>
          <span class="stat-foot">同学丢了东西</span>
        </div>
        <div class="stat-card found">
          <span class="stat-label">招领信息</span>
          <span class="stat-num">{{ stats.foundCount }}</span>
          <span class="stat-foot">好心人已捡到</span>
        </div>
        <div class="stat-card done">
          <span class="stat-label">已物归原主</span>
          <span class="stat-num">{{ stats.returnedCount }}</span>
          <span class="stat-foot">认领核验通过</span>
        </div>
      </div>

      <div class="section-head">
        <div class="section-title">
          <h2>最新失物与招领</h2>
          <p>共 {{ total }} 条信息，点击卡片查看详情并联系发布者</p>
        </div>
        <div class="head-right">
          <div class="sort-switch">
            <button class="sort-btn" :class="{ active: sort === 'latest' }" @click="changeSort('latest')">最新发布</button>
            <button class="sort-btn" :class="{ active: sort === 'hot' }" @click="changeSort('hot')">最多浏览</button>
          </div>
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
        </div>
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
const sort = ref('latest')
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
      sort: sort.value,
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

/** 切换排序：最新发布 / 最多浏览 */
function changeSort(value) {
  if (sort.value === value) return
  sort.value = value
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
/* ---------------- 顶部横幅 ---------------- */
.hero {
  position: relative;
  overflow: hidden;
  padding: 76px 20px 118px;
  background: radial-gradient(1200px 420px at 50% -140px, #4b86ff 0%, #2f6ef2 42%, #1d4fc4 100%);
}
.hero .glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
  pointer-events: none;
}
.hero .g1 {
  width: 460px;
  height: 460px;
  left: -140px;
  top: -220px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.22), rgba(255, 255, 255, 0));
}
.hero .g2 {
  width: 520px;
  height: 520px;
  right: -180px;
  bottom: -300px;
  background: radial-gradient(circle, rgba(56, 216, 205, 0.35), rgba(56, 216, 205, 0));
}
.hero-inner {
  position: relative;
  max-width: 780px;
  margin: 0 auto;
  text-align: center;
  color: #fff;
}
.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 7px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.24);
  font-size: 12.5px;
  letter-spacing: 0.4px;
  backdrop-filter: blur(6px);
}
.eyebrow i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #7ff0e3;
  box-shadow: 0 0 0 4px rgba(127, 240, 227, 0.22);
}
.hero h1 {
  margin-top: 20px;
  font-size: 42px;
  line-height: 1.25;
  font-weight: 800;
  letter-spacing: 1px;
  text-shadow: 0 6px 24px rgba(10, 30, 90, 0.28);
}
.hero p {
  margin-top: 16px;
  font-size: 15px;
  color: rgba(255, 255, 255, 0.86);
  line-height: 1.8;
}
.search-box {
  margin: 32px auto 0;
  max-width: 700px;
  background: #fff;
  border-radius: 16px;
  padding: 7px 7px 7px 16px;
  display: flex;
  align-items: center;
  gap: 10px;
  box-shadow: 0 20px 46px rgba(9, 30, 88, 0.28);
}
.search-ico {
  color: #9aa4bb;
  display: flex;
  flex: none;
}
.search-box input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  font-size: 15px;
  padding: 8px 0;
  color: var(--text);
  background: transparent;
}
.search-btn {
  padding: 12px 36px;
  font-size: 15px;
  border-radius: 12px;
  font-weight: 600;
  flex: none;
}
.hero-meta {
  margin-top: 22px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.78);
}
.hero-meta b {
  color: #fff;
  font-size: 16px;
  margin: 0 2px;
}

/* ---------------- 待审核提示 ---------------- */
.pending-alert {
  margin-top: 22px;
  border-radius: 12px;
}
.pending-alert :deep(.el-alert__title) {
  white-space: normal;
  line-height: 1.6;
}

/* ---------------- 数据卡 ---------------- */
.stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
  margin-top: 22px;
  position: relative;
  z-index: 5;
}
.stats-offset {
  margin-top: -58px;
}
.stat-card {
  background: #fff;
  border-radius: 16px;
  padding: 20px 22px 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  box-shadow: 0 14px 34px rgba(21, 41, 88, 0.1);
  border-top: 3px solid var(--primary);
}
.stat-card.lost {
  border-top-color: var(--pink);
}
.stat-card.found {
  border-top-color: var(--teal);
}
.stat-card.done {
  border-top-color: #7a5cf0;
}
.stat-label {
  font-size: 13px;
  color: var(--gray);
}
.stat-num {
  font-size: 30px;
  font-weight: 800;
  line-height: 1.1;
  color: var(--text);
}
.stat-foot {
  font-size: 12px;
  color: #a6aec0;
}

/* ---------------- 列表区 ---------------- */
.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
  margin: 42px 0 16px;
}
.section-title h2 {
  font-size: 21px;
  margin-bottom: 6px;
}
.section-title p {
  font-size: 13px;
  color: var(--gray);
}
.head-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.sort-switch {
  display: flex;
  align-items: center;
  gap: 4px;
  background: #fff;
  border: 1px solid #e8ecf6;
  border-radius: 999px;
  padding: 3px;
}
.sort-btn {
  border: none;
  background: transparent;
  color: #7b8499;
  font-size: 12.5px;
  padding: 6px 14px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.18s;
}
.sort-btn:hover {
  color: var(--primary);
}
.sort-btn.active {
  background: #eef4ff;
  color: var(--primary);
  font-weight: 600;
}
.tabs {
  display: flex;
  background: #fff;
  border-radius: 12px;
  padding: 4px;
  box-shadow: 0 6px 18px rgba(21, 41, 88, 0.07);
}
.tab {
  background: transparent;
  border: none;
  color: #5a6478;
  font-size: 14px;
  padding: 9px 24px;
  border-radius: 9px;
  cursor: pointer;
  transition: all 0.18s;
}
.tab:hover {
  color: var(--primary);
}
.tab.active {
  background: linear-gradient(135deg, #3f80ff, #2f6ef2);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 6px 16px rgba(47, 110, 242, 0.3);
}
.chips {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}
.chip {
  background: #fff;
  color: #5a6478;
  font-size: 13.5px;
  padding: 8px 18px;
  border-radius: 999px;
  border: 1px solid #e8ecf6;
  cursor: pointer;
  transition: all 0.18s;
}
.chip:hover {
  border-color: #c6d6f8;
  color: var(--primary);
  transform: translateY(-1px);
}
.chip.active {
  background: #eef4ff;
  border-color: #bcd2ff;
  color: var(--primary);
  font-weight: 600;
}
.list-wrap {
  min-height: 240px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}
.pager {
  display: flex;
  justify-content: center;
  padding: 30px 0 6px;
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
  .stats-offset {
    margin-top: 22px;
  }
}
@media (max-width: 720px) {
  .grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .hero {
    padding: 56px 20px 64px;
  }
  .hero h1 {
    font-size: 26px;
  }
  .search-box {
    flex-wrap: wrap;
    padding: 12px 14px;
  }
  .search-btn {
    width: 100%;
  }
}
@media (max-width: 520px) {
  .grid,
  .stats {
    grid-template-columns: 1fr;
  }
}
</style>
