<template>
  <div class="page">
    <div class="container">
      <div class="head">
        <div>
          <h2>管理后台</h2>
          <p>信息审核、业务数据统计与状态流转管理</p>
        </div>
        <el-button :icon="null" @click="loadAll">刷新数据</el-button>
      </div>

      <el-tabs v-model="activeTab" class="tabs">
        <el-tab-pane label="待审核信息" name="audit">
          <el-table v-loading="auditLoading" :data="pending" stripe class="table">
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
            <el-table-column label="发布人" width="120" prop="nickname" />
            <el-table-column label="提交时间" width="160">
              <template #default="{ row }">{{ row.createdAt?.replace('T', ' ').slice(0, 16) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button size="small" type="success" @click="audit(row, 'PUBLISHED')">通过</el-button>
                <el-button size="small" type="danger" plain @click="audit(row, 'REJECTED')">驳回</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!auditLoading && !pending.length" description="暂无待审核信息" />
        </el-tab-pane>

        <el-tab-pane label="数据看板" name="dashboard">
          <div class="stat-row">
            <div class="stat-card">
              <span class="label">信息总数</span>
              <span class="num">{{ stats.total }}</span>
            </div>
            <div class="stat-card">
              <span class="label">失物求助</span>
              <span class="num pink">{{ stats.lostCount }}</span>
            </div>
            <div class="stat-card">
              <span class="label">招领信息</span>
              <span class="num teal">{{ stats.foundCount }}</span>
            </div>
            <div class="stat-card">
              <span class="label">已物归原主</span>
              <span class="num">{{ stats.returnedCount }}</span>
            </div>
            <div class="stat-card">
              <span class="label">注册用户</span>
              <span class="num">{{ stats.userCount }}</span>
            </div>
            <div class="stat-card">
              <span class="label">待审核</span>
              <span class="num warning">{{ stats.pendingCount }}</span>
            </div>
          </div>

          <div class="charts">
            <div class="chart-card">
              <h3>各分类信息占比</h3>
              <div ref="pieRef" class="chart"></div>
            </div>
            <div class="chart-card">
              <h3>近 7 天发布趋势</h3>
              <div ref="lineRef" class="chart"></div>
            </div>
            <div class="chart-card wide">
              <h3>信息状态分布</h3>
              <div ref="barRef" class="chart short"></div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { itemApi, statsApi } from '../api'

const activeTab = ref('audit')
const pending = ref([])
const auditLoading = ref(false)
const stats = reactive({
  total: 0,
  lostCount: 0,
  foundCount: 0,
  returnedCount: 0,
  pendingCount: 0,
  userCount: 0,
  categoryStats: [],
  trend: [],
  statusStats: []
})

const pieRef = ref(null)
const lineRef = ref(null)
const barRef = ref(null)
let pieChart = null
let lineChart = null
let barChart = null

async function loadPending() {
  auditLoading.value = true
  try {
    const data = await itemApi.page({ status: 'PENDING', page: 1, size: 30 })
    pending.value = data.list
  } finally {
    auditLoading.value = false
  }
}

async function loadStats() {
  const data = await statsApi.overview()
  Object.assign(stats, data)
  await nextTick()
  renderCharts()
}

function renderCharts() {
  if (activeTab.value !== 'dashboard') return

  if (!pieChart && pieRef.value) {
    pieChart = echarts.init(pieRef.value, null, {
      renderer: 'canvas',
      width: pieRef.value.clientWidth || 480,
      height: pieRef.value.clientHeight || 300
    })
  }
  if (!lineChart && lineRef.value) lineChart = echarts.init(lineRef.value)
  if (!barChart && barRef.value) barChart = echarts.init(barRef.value)

  pieChart?.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, icon: 'circle' },
    series: [
      {
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['50%', '44%'],
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{c} 条' },
        data: stats.categoryStats.map((c) => ({ name: c.name, value: c.value }))
      }
    ]
  })

  lineChart?.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: stats.trend.map((t) => t.name), boundaryGap: false },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        type: 'line',
        smooth: true,
        symbolSize: 7,
        data: stats.trend.map((t) => t.value),
        lineStyle: { width: 3, color: '#2f6ef2' },
        itemStyle: { color: '#2f6ef2' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(47,110,242,0.28)' },
            { offset: 1, color: 'rgba(47,110,242,0.02)' }
          ])
        }
      }
    ]
  })

  barChart?.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: stats.statusStats.map((s) => s.name) },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        type: 'bar',
        barWidth: 42,
        data: stats.statusStats.map((s) => s.value),
        itemStyle: {
          borderRadius: [6, 6, 0, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#38c9c1' },
            { offset: 1, color: '#2f6ef2' }
          ])
        }
      }
    ]
  })

  // 图表容器在标签页切换后才获得真实尺寸，补一次 resize 防止饼图挤在左上角
  requestAnimationFrame(() => {
    pieChart?.resize()
    lineChart?.resize()
    barChart?.resize()
  })
}

async function audit(row, status) {
  try {
    await itemApi.changeStatus(row.id, status)
    ElMessage.success(status === 'PUBLISHED' ? '审核通过，已展示到首页' : '已驳回该信息')
    loadPending()
    loadStats()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function loadAll() {
  loadPending()
  loadStats()
}

function handleResize() {
  pieChart?.resize()
  lineChart?.resize()
  barChart?.resize()
}

watch(activeTab, async (value) => {
  if (value === 'dashboard') {
    await nextTick()
    // 标签页刚显示时容器尺寸可能仍为 0，先销毁旧实例，待布局稳定后重建图表
    pieChart?.dispose()
    lineChart?.dispose()
    barChart?.dispose()
    pieChart = null
    lineChart = null
    barChart = null
    setTimeout(() => {
      renderCharts()
      handleResize()
    }, 120)
  }
})

onMounted(() => {
  loadAll()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  pieChart?.dispose()
  lineChart?.dispose()
  barChart?.dispose()
})
</script>

<style scoped>
.head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin: 30px 0 10px;
}
.head h2 {
  font-size: 24px;
  margin-bottom: 6px;
}
.head p {
  font-size: 13.5px;
  color: var(--gray);
}
.table {
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
  margin-top: 8px;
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
}
.sub {
  font-size: 12.5px;
  color: #98a1b3;
  margin-top: 2px;
}
.stat-row {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 16px;
  margin: 8px 0 20px;
}
.stat-card {
  background: #fff;
  border-radius: 12px;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  box-shadow: 0 6px 18px rgba(28, 45, 90, 0.06);
}
.stat-card .label {
  font-size: 13px;
  color: var(--gray);
}
.stat-card .num {
  font-size: 26px;
  font-weight: 800;
  color: var(--primary);
}
.num.teal {
  color: var(--teal);
}
.num.pink {
  color: var(--pink);
}
.num.warning {
  color: #e6a23c;
}
.charts {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 18px;
}
.chart-card {
  background: #fff;
  border-radius: 14px;
  padding: 18px;
  box-shadow: 0 6px 18px rgba(28, 45, 90, 0.06);
}
.chart-card.wide {
  grid-column: 1 / -1;
}
.chart-card h3 {
  font-size: 15px;
  margin-bottom: 10px;
}
.chart {
  width: 100%;
  height: 300px;
}
.chart.short {
  height: 220px;
}
@media (max-width: 1024px) {
  .stat-row {
    grid-template-columns: repeat(3, 1fr);
  }
  .charts {
    grid-template-columns: 1fr;
  }
}
</style>
