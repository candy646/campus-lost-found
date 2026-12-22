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
            <span class="report-link" @click="reportDialog = true">举报不实信息</span>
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
            <div v-if="item.status === 'RETURNED' && item.claimantNickname" class="meta-row">
              <span class="key">认领人</span>
              <span class="claimant">{{ item.claimantNickname }}</span>
            </div>
          </div>

          <p class="desc">{{ item.description }}</p>

          <div class="actions">
            <el-button type="primary" size="large" @click="focusMessage">联系发布者 / 留言</el-button>
            <el-button v-if="canClaim && !myClaim" type="warning" size="large" @click="claimDialog = true">
              我要认领这件物品
            </el-button>
            <el-tag v-if="myClaim" :type="claimTagType(myClaim.status)" size="large" class="claim-state">
              我的认领申请：{{ claimStatusText(myClaim.status) }}
            </el-tag>
            <el-button
              v-if="myClaim && myClaim.status === 'PENDING'"
              size="large"
              @click="cancelMyClaim"
            >
              撤回申请
            </el-button>
            <el-button size="large" class="fav-btn" :class="{ on: favorited }" @click="toggleFavorite">
              {{ favorited ? '★ 已收藏' : '☆ 收藏' }}<span v-if="favCount" class="fav-count">{{ favCount }}</span>
            </el-button>
            <el-button
              v-if="isOwner && item.status === 'PUBLISHED'"
              type="success"
              size="large"
              @click="changeStatus('RETURNED')"
            >
              标记为已归还
            </el-button>
            <el-button v-if="isOwner || isAdmin()" size="large" @click="router.push({ path: '/publish', query: { id: item.id } })">
              {{ isOwner ? '编辑' : '修改信息' }}
            </el-button>
            <el-button v-if="isOwner" size="large" type="danger" plain @click="removeItem">删除</el-button>
          </div>

          <div v-if="item.status === 'RETURNED'" class="returned-tip">
            <span class="dot"></span>
            这件物品已通过认领核验归还给
            <b>{{ item.claimantNickname || '失主' }}</b>
            ，信息仅作记录保留。
          </div>

          <div v-if="item.status === 'REJECTED'" class="offline-tip">
            <div class="offline-title">该信息已被管理员下架，已从首页移除</div>
            <div class="offline-reason">
              下架理由：{{ item.rejectReason || '不符合平台发布规范' }}
            </div>
            <div class="offline-foot">
              <span>修改内容后重新提交，审核通过才会再次展示（管理员不能直接恢复上架）。</span>
              <el-button v-if="isOwner" size="small" type="primary" @click="router.push({ path: '/publish', query: { id: item.id } })">
                修改并重新提交
              </el-button>
            </div>
          </div>

          <div v-if="item.status === 'PENDING'" class="offline-tip pending">
            <div class="offline-title">该信息正在等待管理员审核</div>
            <div class="offline-foot"><span>审核通过后会出现在首页，结果会通过站内通知告知你。</span></div>
          </div>
        </div>
      </div>

      <div v-if="showClaims" ref="claimBox" class="claims">
        <h3>
          认领申请（{{ claims.length }} 条）
          <span class="msg-tip">核对申请人描述的特征与凭证，通过后信息自动变为已归还并记录认领人</span>
        </h3>
        <div v-if="claims.length" class="claim-list">
          <div v-for="c in claims" :key="c.id" class="claim-card" :class="{ done: c.status !== 'PENDING' }">
            <div class="claim-head">
              <span class="claim-user">
                {{ c.applicantNickname }}
                <el-tag size="small" :type="claimTagType(c.status)" effect="light">{{ claimStatusText(c.status) }}</el-tag>
              </span>
              <span class="time">{{ pretty(c.createdAt) }}</span>
            </div>
            <p class="claim-feature">{{ c.features }}</p>
            <div class="claim-meta">
              <span v-if="c.lostPlace">丢失地点：{{ c.lostPlace }}</span>
              <span v-if="c.lostTime">丢失时间：{{ pretty(c.lostTime) }}</span>
              <span v-if="c.contact">联系方式：{{ c.contact }}</span>
            </div>
            <div v-if="c.evidenceUrl" class="claim-evidence">
              <el-image :src="c.evidenceUrl" :preview-src-list="[c.evidenceUrl]" fit="cover" class="evidence-img" />
              <span class="evidence-tip">凭证照片</span>
            </div>
            <div v-if="c.status !== 'PENDING'" class="claim-handle">
              处理人 {{ c.handledBy }} · {{ pretty(c.handledAt) }}
              <span v-if="c.rejectReason"> · 理由：{{ c.rejectReason }}</span>
            </div>
            <div v-if="c.status === 'PENDING' && canReview" class="claim-actions">
              <el-button size="small" type="success" @click="reviewClaim(c, 'APPROVED')">核验通过并归还</el-button>
              <el-button size="small" type="danger" plain @click="reviewClaim(c, 'REJECTED')">驳回</el-button>
            </div>
          </div>
        </div>
        <el-empty v-else description="还没有人提交认领申请" :image-size="60" />
      </div>

      <div ref="messageBox" class="messages">
        <h3>
          留言区（{{ publishedCount }} 条）
          <span class="msg-tip">留言需管理员审核后才会公开显示，审核通过前只有你自己能看到</span>
        </h3>
        <div v-if="messages.length" class="message-list">
          <div v-for="msg in messages" :key="msg.id" class="message" :class="{ 'msg-pending': msg.status !== 'PUBLISHED' }">
            <div class="avatar">{{ (msg.nickname || '匿').slice(0, 1) }}</div>
            <div class="message-body">
              <div class="message-head">
                <span class="name">
                  {{ msg.nickname }}
                  <el-tag v-if="msg.status === 'PENDING'" size="small" type="warning" effect="plain">待审核</el-tag>
                  <el-tag v-else-if="msg.status === 'REJECTED'" size="small" type="danger" effect="plain">未通过</el-tag>
                </span>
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

      <div v-if="related.length" class="related">
        <h3>同类物品，也许你在找它们</h3>
        <div class="related-grid">
          <div v-for="r in related" :key="r.id" class="related-card" @click="openRelated(r)">
            <img v-if="r.imageUrl" :src="r.imageUrl" :alt="r.title" />
            <div v-else class="related-noimg">无图</div>
            <div class="related-body">
              <div class="related-title">{{ r.title }}</div>
              <div class="related-sub">{{ r.categoryName }} · {{ r.location }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="claimDialog" title="提交认领申请" width="580px" :close-on-click-modal="false">
      <p class="dialog-tip">
        请尽量写清只有失主才知道的特征（刻字、划痕、内含物品等），发布者核对后会尽快回复，凭证仅发布者与管理员可见。
      </p>
      <el-form label-width="88px" label-position="right">
        <el-form-item label="物品特征" required>
          <el-input
            v-model="claimForm.features"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="例如：耳机盒盖内侧写着我的学号后四位 2159，左耳塞有一处划痕"
          />
        </el-form-item>
        <el-form-item label="丢失地点">
          <el-input v-model="claimForm.lostPlace" placeholder="例如：图书馆四楼自习区" />
        </el-form-item>
        <el-form-item label="丢失时间">
          <el-date-picker
            v-model="claimForm.lostTime"
            type="datetime"
            placeholder="选择大致时间"
            format="YYYY-MM-DD HH:mm"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="联系方式">
          <el-input v-model="claimForm.contact" placeholder="手机号或常用联系方式" />
        </el-form-item>
        <el-form-item label="凭证照片">
          <div class="upload-row">
            <el-upload :show-file-list="false" :http-request="uploadEvidence" accept="image/*">
              <el-button :loading="uploading">上传凭证</el-button>
            </el-upload>
            <div v-if="claimForm.evidenceUrl" class="evidence-preview">
              <el-image :src="claimForm.evidenceUrl" fit="cover" class="evidence-img" :preview-src-list="[claimForm.evidenceUrl]" />
              <el-button link type="danger" size="small" @click="claimForm.evidenceUrl = ''">移除</el-button>
            </div>
            <span v-else class="upload-tip">可选，如购买记录、物品合影、编号照片</span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="claimDialog = false">取消</el-button>
        <el-button type="primary" :loading="submittingClaim" @click="submitClaim">提交申请</el-button>
      </template>
    </el-dialog>

    <!-- 举报 -->
    <el-dialog v-model="reportDialog" title="举报不实信息" width="480px">
      <p class="report-tip">如果该信息为虚假、广告或已过期内容，请说明原因，管理员核实后会下架处理。</p>
      <el-input
        v-model="reportReason"
        type="textarea"
        :rows="3"
        maxlength="300"
        show-word-limit
        placeholder="例如：这条招领信息留的是广告电话，物品与描述不符"
      />
      <template #footer>
        <el-button @click="reportDialog = false">取消</el-button>
        <el-button type="danger" :loading="reporting" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>
  </div>

  <!-- 信息不存在 / 未审核 / 已下架：给出明确提示，避免空白页 -->
  <div v-else-if="loadError" class="page">
    <div class="container empty-wrap">
      <el-empty :description="loadError" :image-size="120">
        <el-button type="primary" @click="router.push('/')">返回首页看看其他信息</el-button>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { itemApi, claimApi, uploadApi, favoriteApi, reportApi } from '../api'
import { userStore, isAdmin } from '../store/user'

const route = useRoute()
const router = useRouter()
const item = ref(null)
const messages = ref([])
const content = ref('')
const sending = ref(false)
const messageBox = ref(null)
/* 详情加载失败（信息被删除 / 待审核 / 已下架）时给出提示，而不是空白页 */
const loadError = ref('')
/* 同类推荐 */
const related = ref([])

function openRelated(r) {
  router.push(`/item/${r.id}`).then(() => window.scrollTo({ top: 0, behavior: 'smooth' }))
}

async function loadRelated() {
  if (!item.value) return
  try {
    const data = await itemApi.page({
      status: 'PUBLISHED',
      categoryId: item.value.categoryId || undefined,
      type: item.value.type || undefined,
      page: 1,
      size: 5
    })
    related.value = (data.list || []).filter((x) => x.id !== item.value.id).slice(0, 4)
  } catch (e) {
    related.value = []
  }
}

/* ---------------- 认领申请 ---------------- */
const claims = ref([])
const myClaim = ref(null)
const claimDialog = ref(false)
const submittingClaim = ref(false)
const uploading = ref(false)
const claimForm = reactive({ features: '', lostPlace: '', lostTime: '', contact: '', evidenceUrl: '' })

const isOwner = computed(() => item.value && userStore.user && item.value.userId === userStore.user.id)
const publishedCount = computed(() => messages.value.filter((m) => m.status === 'PUBLISHED').length)

/* ---------------- 收藏与举报 ---------------- */
const favorited = ref(false)
const favCount = ref(0)
const reportDialog = ref(false)
const reportReason = ref('')
const reporting = ref(false)

async function loadFavorite() {
  if (!item.value) return
  try {
    const data = await favoriteApi.state(item.value.id)
    favorited.value = !!data.favorited
    favCount.value = data.count || 0
  } catch (e) {
    favorited.value = false
  }
}

async function toggleFavorite() {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    const data = await favoriteApi.toggle(item.value.id)
    favorited.value = !!data.favorited
    favCount.value = data.count || 0
    ElMessage.success(favorited.value ? '已收藏，可在「我的发布 → 我收藏的」查看' : '已取消收藏')
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
  }
}

async function submitReport() {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!reportReason.value.trim()) {
    ElMessage.warning('请填写举报原因')
    return
  }
  reporting.value = true
  try {
    await reportApi.create(item.value.id, reportReason.value.trim())
    reportDialog.value = false
    reportReason.value = ''
    ElMessage.success('举报已提交，管理员核实后会处理并通知你')
  } catch (e) {
    ElMessage.error(e.message || '举报失败')
  } finally {
    reporting.value = false
  }
}
/** 只有已发布信息、登录且不是发布者本人、且不是管理员时才能提交认领 */
const canClaim = computed(
  () => !!userStore.token && !isOwner.value && !isAdmin() && item.value?.status === 'PUBLISHED'
)
/** 认领申请只由发布者（失主/拾到者）本人核验，管理员不参与认领流程 */
const canReview = computed(() => isOwner.value)
const showClaims = computed(() => canReview.value && !!item.value)

function claimStatusText(status) {
  return { PENDING: '待核验', APPROVED: '已通过', REJECTED: '未通过', CANCELED: '已撤回' }[status] || status
}

function claimTagType(status) {
  return { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger', CANCELED: 'info' }[status] || 'info'
}

/** 申请人撤回自己待核验的认领申请 */
async function cancelMyClaim() {
  try {
    await ElMessageBox.confirm('确认撤回这条认领申请？撤回后如需认领可重新提交。', '撤回申请', {
      type: 'warning',
      confirmButtonText: '确认撤回',
      cancelButtonText: '取消'
    })
    await claimApi.cancel(myClaim.value.id)
    ElMessage.success('已撤回认领申请')
    await loadClaims()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '撤回失败')
  }
}

async function loadClaims() {
  if (!userStore.token) {
    claims.value = []
    myClaim.value = null
    return
  }
  try {
    myClaim.value = await claimApi.myClaim(item.value.id)
  } catch (e) {
    myClaim.value = null
  }
  if (canReview.value) {
    try {
      claims.value = await claimApi.listByItem(item.value.id)
    } catch (e) {
      claims.value = []
    }
  }
}

async function uploadEvidence(options) {
  uploading.value = true
  try {
    const data = await uploadApi.upload(options.file)
    claimForm.evidenceUrl = data.url
    ElMessage.success('凭证已上传')
  } catch (e) {
    ElMessage.error(e.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

async function submitClaim() {
  if (!claimForm.features.trim()) {
    ElMessage.warning('请先描述物品特征，方便发布者核对')
    return
  }
  submittingClaim.value = true
  try {
    await claimApi.apply(item.value.id, {
      features: claimForm.features.trim(),
      lostPlace: claimForm.lostPlace || null,
      lostTime: claimForm.lostTime || null,
      contact: claimForm.contact || null,
      evidenceUrl: claimForm.evidenceUrl || null
    })
    claimDialog.value = false
    ElMessage.success('认领申请已提交，核验结果会通过站内通知告知你')
    await loadClaims()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submittingClaim.value = false
  }
}

async function reviewClaim(claim, status) {
  try {
    let reason = null
    if (status === 'APPROVED') {
      await ElMessageBox.confirm(
        `确认「${claim.applicantNickname}」描述的特征与实物一致？确认后信息将标记为已归还，并自动关闭其他认领申请。`,
        '核验通过',
        { confirmButtonText: '确认归还', cancelButtonText: '再看看', type: 'warning' }
      )
    } else {
      const { value } = await ElMessageBox.prompt('请填写驳回理由，申请人会收到通知', '驳回认领申请', {
        confirmButtonText: '确定驳回',
        cancelButtonText: '取消',
        inputPlaceholder: '例如：描述的特征与实物不符'
      })
      reason = value
    }
    await claimApi.review(claim.id, status, reason)
    ElMessage.success(status === 'APPROVED' ? '已核验通过，物品标记为已归还' : '已驳回该认领申请')
    item.value = await itemApi.detail(item.value.id)
    await loadClaims()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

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
  return { PENDING: '待审核', PUBLISHED: '已发布', RETURNED: '已归还', REJECTED: '已下架' }[status] || status
}

function statusType(status) {
  return { PENDING: 'warning', PUBLISHED: 'primary', RETURNED: 'success', REJECTED: 'danger' }[status] || 'info'
}

function pretty(value) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 16)
}

async function load() {
  loadError.value = ''
  try {
    item.value = await itemApi.detail(route.params.id)
  } catch (e) {
    item.value = null
    loadError.value = e.message || '这条信息暂时无法查看'
    return
  }
  messages.value = await itemApi.messages(route.params.id)
  claimForm.contact = userStore.user?.phone || ''
  await loadClaims()
  await loadFavorite()
  loadRelated()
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
    ElMessage.success('留言已提交，管理员审核通过后其他同学才能看到')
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
.empty-wrap {
  padding: 80px 0 100px;
}
/* 收藏按钮与举报入口 */
.fav-btn.on {
  border-color: #f7ba2a;
  color: #b8860b;
  background: #fffaf0;
}
.fav-count {
  margin-left: 4px;
  font-size: 12px;
  color: #a97e14;
}
.report-btn {
  color: #98a1b3;
}
/* 举报入口：放在标签行最右侧，弱化为次要操作 */
.report-link {
  margin-left: auto;
  font-size: 12.5px;
  color: #a2aabc;
  cursor: pointer;
  transition: color 0.18s;
}
.report-link:hover {
  color: #f56c6c;
  text-decoration: underline;
}
.report-tip {
  margin: 0 0 12px;
  font-size: 13px;
  color: #6b7488;
  line-height: 1.7;
}
/* ---------- 同类推荐 ---------- */
.related {
  margin: 26px 0 60px;
}
.related h3 {
  font-size: 16px;
  color: #1f2534;
  margin-bottom: 14px;
}
.related-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
.related-card {
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid rgba(233, 238, 249, 0.9);
  box-shadow: 0 10px 26px rgba(21, 41, 88, 0.06);
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}
.related-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 16px 34px rgba(21, 41, 88, 0.12);
}
.related-card img,
.related-noimg {
  width: 100%;
  height: 120px;
  object-fit: cover;
  display: block;
  background: #eef1f7;
}
.related-noimg {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #aab2c3;
  font-size: 12px;
}
.related-body {
  padding: 10px 12px 14px;
}
.related-title {
  font-size: 13.5px;
  font-weight: 600;
  color: #1f2534;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.related-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #98a1b3;
}
@media (max-width: 900px) {
  .related-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
.crumb {
  margin: 26px 0 16px;
}
.detail {
  display: flex;
  gap: 26px;
  background: #fff;
  border-radius: 18px;
  padding: 22px;
  box-shadow: 0 12px 34px rgba(21, 41, 88, 0.08);
  border: 1px solid rgba(233, 238, 249, 0.9);
}
.media {
  width: 430px;
  height: 330px;
  border-radius: 14px;
  overflow: hidden;
  flex: none;
  background: #eef1f7;
}
.media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}
.media:hover img {
  transform: scale(1.04);
}
.no-img {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #a9b3c7;
  font-size: 13px;
  background: linear-gradient(135deg, #f1f4fb, #e7ecf7);
}
.info {
  flex: 1;
  min-width: 0;
}
.tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}
.views {
  margin-left: auto;
  font-size: 12.5px;
  color: #98a1b3;
}
.info h1 {
  font-size: 25px;
  line-height: 1.35;
  margin-bottom: 16px;
  letter-spacing: 0.2px;
}
.meta {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px 22px;
  font-size: 13.5px;
  color: #3b4457;
  background: #f7f9fe;
  border: 1px solid #eef2fa;
  border-radius: 12px;
  padding: 16px 18px;
}
.meta-row {
  display: flex;
  gap: 10px;
  align-items: baseline;
}
.key {
  color: #98a1b3;
  flex: none;
  font-size: 12.5px;
}
.desc {
  margin: 18px 0 20px;
  font-size: 14px;
  line-height: 1.9;
  color: #4a5364;
}
.actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  padding-top: 18px;
  border-top: 1px dashed var(--line);
}
.messages {
  margin-top: 22px;
  background: #fff;
  border-radius: 18px;
  padding: 22px 24px 24px;
  box-shadow: 0 12px 34px rgba(21, 41, 88, 0.07);
  border: 1px solid rgba(233, 238, 249, 0.9);
}
.messages h3 {
  font-size: 17px;
  margin-bottom: 14px;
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
.claimant {
  font-weight: 600;
  color: #1f9d76;
}
.muted {
  color: #98a1b3;
}
.message {
  display: flex;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px solid #f3f6fb;
}
.avatar {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: linear-gradient(135deg, #eaf1ff, #dfeaff);
  color: var(--primary);
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.message-body {
  flex: 1;
  min-width: 0;
}
.message-head {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 5px;
}
.name {
  font-weight: 600;
  color: #3b4457;
  display: inline-flex;
  align-items: center;
  gap: 6px;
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
.msg-pending {
  background: #fffbf0;
  border-radius: 12px;
  border-bottom-color: transparent;
  padding-left: 12px;
  padding-right: 12px;
  margin: 4px 0;
}
.message-body p {
  font-size: 13.5px;
  color: #4a5364;
  line-height: 1.75;
  word-break: break-word;
}
.message-form {
  margin-top: 18px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  align-items: flex-end;
}
.login-tip {
  margin-top: 18px;
  text-align: center;
  font-size: 13.5px;
  color: var(--gray);
  background: #f7f9fe;
  border-radius: 12px;
  padding: 14px;
}
.login-tip a {
  color: var(--primary);
  font-weight: 600;
}
@media (max-width: 860px) {
  .detail {
    flex-direction: column;
    padding: 16px;
  }
  .media {
    width: 100%;
    height: 240px;
  }
  .meta {
    grid-template-columns: 1fr;
  }
}

/* ---------- 认领申请 ---------- */
.claim-state {
  height: 44px;
  align-self: center;
}
.returned-tip {
  margin-top: 16px;
  padding: 13px 16px;
  background: linear-gradient(135deg, #eefaf4, #e8f8f1);
  border: 1px solid #cfeee0;
  border-radius: 12px;
  font-size: 13.5px;
  color: #1f7150;
  display: flex;
  align-items: center;
  gap: 8px;
}
.returned-tip .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #2fb37f;
  box-shadow: 0 0 0 4px rgba(47, 179, 127, 0.16);
}
.offline-tip {
  margin-top: 16px;
  padding: 14px 16px;
  background: linear-gradient(135deg, #fff6f5, #fff1ef);
  border: 1px solid #fbd9d4;
  border-radius: 12px;
  font-size: 13.5px;
  color: #b3453c;
  line-height: 1.7;
}
.offline-tip.pending {
  background: linear-gradient(135deg, #fffaf0, #fff5e4);
  border-color: #fbe6bd;
  color: #96651a;
}
.offline-title {
  font-weight: 700;
  margin-bottom: 4px;
}
.offline-reason {
  color: #8a4a44;
}
.offline-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 8px;
  font-size: 12.5px;
  color: #8a93a6;
}
.claims {
  margin-top: 22px;
  background: #fff;
  border-radius: 18px;
  padding: 22px 24px;
  box-shadow: 0 12px 34px rgba(21, 41, 88, 0.07);
  border: 1px solid rgba(233, 238, 249, 0.9);
}
.claims h3 {
  font-size: 17px;
  margin-bottom: 14px;
  display: flex;
  align-items: baseline;
  gap: 10px;
  flex-wrap: wrap;
}
.claim-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.claim-card {
  border: 1px solid #eef2fa;
  border-radius: 14px;
  padding: 15px 17px;
  background: linear-gradient(180deg, #fbfcff, #f8faff);
}
.claim-card.done {
  background: #fff;
}
.claim-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.claim-user {
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}
.claim-head .time {
  font-size: 12.5px;
  color: #98a1b3;
}
.claim-feature {
  margin: 9px 0;
  font-size: 13.5px;
  color: #3b4457;
  line-height: 1.75;
}
.claim-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 12.5px;
  color: #79839a;
}
.claim-evidence {
  margin-top: 10px;
  display: flex;
  align-items: center;
  gap: 10px;
}
.evidence-img {
  width: 104px;
  height: 78px;
  border-radius: 10px;
  border: 1px solid #eef1f7;
}
.evidence-tip {
  font-size: 12px;
  color: #a2aabc;
}
.claim-handle {
  margin-top: 10px;
  font-size: 12.5px;
  color: #98a1b3;
}
.claim-actions {
  margin-top: 12px;
  display: flex;
  gap: 10px;
}
.dialog-tip {
  font-size: 13px;
  color: #79839a;
  line-height: 1.75;
  margin-bottom: 14px;
  background: #f7f9fe;
  border-radius: 10px;
  padding: 10px 12px;
}
.upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.upload-tip {
  font-size: 12.5px;
  color: #a2aabc;
}
.evidence-preview {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
