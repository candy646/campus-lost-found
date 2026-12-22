<template>
  <div class="admin">
    <!-- 左侧导航 -->
    <aside class="side">
      <div class="brand">
        <div class="logo">寻</div>
        <div class="brand-text">
          <strong>校园失物招领</strong>
          <span>管理控制台</span>
        </div>
      </div>

      <nav class="nav">
        <button
          v-for="n in navs"
          :key="n.name"
          class="nav-item"
          :class="{ active: activeTab === n.name }"
          @click="activeTab = n.name"
        >
          <svg class="ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
            <path :d="n.icon" />
          </svg>
          <span class="nav-text">{{ n.label }}</span>
          <em v-if="n.badge" class="nav-badge">{{ n.badge }}</em>
        </button>
      </nav>

      <div class="side-foot">
        <div class="who">
          <div class="avatar">{{ (userStore.user?.nickname || 'A').slice(0, 1) }}</div>
          <div class="who-text">
            <strong>{{ userStore.user?.nickname || '管理员' }}</strong>
            <span>{{ userStore.user?.username }}</span>
          </div>
        </div>
        <div class="side-links">
          <a class="danger" @click="doLogout">退出登录</a>
        </div>
      </div>
    </aside>

    <!-- 右侧主区 -->
    <main class="main">
      <header class="topbar">
        <div>
          <h2>{{ currentNav.label }}</h2>
          <p>{{ currentNav.desc }}</p>
        </div>
        <div class="topbar-actions">
          <el-button :loading="refreshing" @click="refreshAll">刷新数据</el-button>
        </div>
      </header>

      <!-- 关键指标 -->
      <section class="kpis">
        <div class="kpi">
          <span class="kpi-label">信息总数（含待审与下架）</span>
          <span class="kpi-num">{{ totalAll }}</span>
          <span class="kpi-foot">已通过：失物 {{ stats.lostCount }} · 招领 {{ stats.foundCount }}</span>
        </div>
        <div class="kpi warn">
          <span class="kpi-label">待审核信息</span>
          <span class="kpi-num">{{ pendingCount }}</span>
          <span class="kpi-foot">审核通过后展示到首页</span>
        </div>
        <div class="kpi">
          <span class="kpi-label">待审核留言</span>
          <span class="kpi-num">{{ pendingMessages.length }}</span>
          <span class="kpi-foot">通过后详情页可见</span>
        </div>
        <div class="kpi ok">
          <span class="kpi-label">已物归原主</span>
          <span class="kpi-num">{{ stats.returnedCount }}</span>
          <span class="kpi-foot">注册用户 {{ stats.userCount }} 人</span>
        </div>
      </section>

      <!-- 商品管理 -->
      <section v-if="activeTab === 'items'" class="card">
        <div class="card-head">
          <div class="card-title">
            <h3>信息列表</h3>
            <span class="card-sub">审核、上下架与编辑都在这里完成，共 {{ allTotal }} 条</span>
          </div>
          <div class="filters">
            <el-select v-model="allQuery.status" placeholder="全部状态" clearable class="w150" @change="searchAll(1)">
              <el-option label="待审核" value="PENDING" />
              <el-option label="已通过" value="PUBLISHED" />
              <el-option label="已下架" value="REJECTED" />
              <el-option label="已物归原主" value="RETURNED" />
            </el-select>
            <el-input
              v-model="allQuery.keyword"
              placeholder="物品名称 / 描述 / 地点"
              clearable
              class="w240"
              @keyup.enter="searchAll(1)"
            />
            <el-button type="primary" @click="searchAll(1)">查询</el-button>
            <el-button :type="allQuery.status === 'PENDING' ? 'warning' : 'default'" plain @click="onlyPending">
              待审核 {{ pendingCount }}
            </el-button>
            <el-button text type="danger" @click="cleanExpired">清理超期下架</el-button>
          </div>
        </div>

        <el-table v-loading="allLoading" :data="allItems" class="table">
          <el-table-column label="物品信息" min-width="260">
            <template #default="{ row }">
              <div class="cell-item">
                <img v-if="row.imageUrl" :src="row.imageUrl" class="thumb" :alt="row.title" />
                <div v-else class="thumb empty">无图</div>
                <div class="cell-text">
                  <div class="title">{{ row.title }}</div>
                  <div class="sub">{{ row.categoryName }} · {{ row.location }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="84">
            <template #default="{ row }">
              <el-tag :type="row.type === 'LOST' ? 'danger' : 'success'" effect="plain" round>
                {{ row.type === 'LOST' ? '失物' : '招领' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="104">
            <template #default="{ row }">
              <el-tag :type="statusType(row.status)" effect="light" round>{{ statusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="发布人" width="96" prop="nickname" />
          <el-table-column label="提交时间" width="146">
            <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="审核留痕" min-width="180">
            <template #default="{ row }">
              <template v-if="row.auditBy">
                <div class="sub">{{ row.auditBy }} · {{ fmt(row.auditAt) }}</div>
                <div v-if="row.rejectReason" class="reason">理由：{{ row.rejectReason }}</div>
              </template>
              <span v-else class="sub">尚未审核</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="286" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 'REJECTED'">
                <span class="wait-tip">等待发布者重新提交</span>
                <div class="wait-sub">{{ rejectLeft(row) }}</div>
              </template>
              <template v-else-if="row.status === 'RETURNED'">
                <el-button size="small" text type="primary" @click="openItem(row)">查看</el-button>
                <span class="claim-by">认领人：{{ row.claimantNickname || '—' }}</span>
              </template>
              <template v-else>
                <el-button size="small" text type="primary" @click="openItem(row)">查看</el-button>
                <el-button size="small" text type="primary" @click="editItem(row)">编辑</el-button>
                <el-button v-if="row.status === 'PENDING'" size="small" type="success" @click="approveItem(row)">通过</el-button>
                <el-button v-if="row.status === 'PENDING'" size="small" plain type="danger" @click="rejectItem(row)">驳回</el-button>
                <el-button
                  v-if="row.status === 'PUBLISHED'"
                  size="small"
                  plain
                  type="warning"
                  @click="offlineItem(row)"
                >
                  下架
                </el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!allLoading && !allItems.length" description="没有符合条件的信息" />
        <div class="pager">
          <el-pagination
            background
            layout="total, prev, pager, next"
            :current-page="allPage"
            :page-size="allSize"
            :total="allTotal"
            @current-change="searchAll"
          />
        </div>
      </section>

      <!-- 留言管理 -->
      <section v-if="activeTab === 'messages'" class="card">
        <div class="card-head">
          <div class="card-title">
            <h3>留言列表</h3>
            <span class="card-sub">留言必须审核通过后才对其他用户可见，违规留言可直接删除并通知留言人</span>
          </div>
          <div class="filters">
            <el-radio-group v-model="messageQuery.status" @change="loadMessages">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="PENDING">待审核 {{ pendingMessages.length }}</el-radio-button>
              <el-radio-button value="PUBLISHED">已通过</el-radio-button>
              <el-radio-button value="REJECTED">已驳回</el-radio-button>
            </el-radio-group>
            <el-input
              v-model="messageQuery.keyword"
              placeholder="留言内容 / 所属物品"
              clearable
              class="w200"
              @keyup.enter="loadMessages"
            />
            <el-button type="primary" @click="loadMessages">查询</el-button>
          </div>
        </div>

        <el-table v-loading="messageLoading" :data="messages" class="table">
          <el-table-column label="留言内容" min-width="300">
            <template #default="{ row }">
              <div class="msg-content">{{ row.content }}</div>
              <div class="sub">留言人：{{ row.nickname }}</div>
            </template>
          </el-table-column>
          <el-table-column label="所属信息" min-width="170">
            <template #default="{ row }">
              <div class="title">{{ row.itemTitle || '信息已删除' }}</div>
              <div class="sub">{{ row.itemType === 'LOST' ? '失物求助' : '招领信息' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusType(row.status)" effect="light" round>{{ statusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="留言时间" width="146">
            <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="审核留痕" min-width="150">
            <template #default="{ row }">
              <div v-if="row.auditBy" class="sub">{{ row.auditBy }} · {{ fmt(row.auditAt) }}</div>
              <div v-if="row.rejectReason" class="sub reason">理由：{{ row.rejectReason }}</div>
              <span v-if="!row.auditBy" class="sub">尚未审核</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="230" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'PENDING'" size="small" type="success" @click="reviewMessage(row, 'PUBLISHED')">通过</el-button>
              <el-button v-if="row.status === 'PENDING'" size="small" plain type="danger" @click="reviewMessage(row, 'REJECTED')">驳回</el-button>
              <el-button v-if="row.status !== 'PENDING'" size="small" plain type="warning" @click="reviewMessage(row, 'REJECTED')">下架</el-button>
              <el-button size="small" text type="danger" @click="deleteMessage(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!messageLoading && !messages.length" description="该状态下暂无留言" />
      </section>

      <!-- 失物台账 -->
      <section v-if="activeTab === 'ledger'" class="card">
        <div class="card-head">
          <div class="card-title">
            <h3>失物台账</h3>
            <span class="card-sub">拾获物品入库建账：登记编号、存放位置与出库去向，物品去向一查便知</span>
          </div>
          <div class="filters">
            <el-radio-group v-model="ledgerStatus" @change="loadLedger">
              <el-radio-button value="PUBLISHED">在库保管</el-radio-button>
              <el-radio-button value="RETURNED">已出库归还</el-radio-button>
              <el-radio-button value="">全部台账</el-radio-button>
            </el-radio-group>
            <el-button text @click="loadLedger">刷新</el-button>
          </div>
        </div>

        <el-table v-loading="ledgerLoading" :data="ledgerItems" class="table">
          <el-table-column label="物品" min-width="240">
            <template #default="{ row }">
              <div class="cell-line">
                <img v-if="row.imageUrl" :src="row.imageUrl" class="mini-thumb" :alt="row.title" />
                <div v-else class="mini-thumb empty">无图</div>
                <div>
                  <div class="title">{{ row.title }}</div>
                  <div class="sub">{{ row.categoryName }} · {{ row.location }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="台账编号" width="130">
            <template #default="{ row }">
              <span v-if="row.ledgerNo" class="ledger-no">{{ row.ledgerNo }}</span>
              <span v-else class="sub">未编号</span>
            </template>
          </el-table-column>
          <el-table-column label="存放位置" min-width="150">
            <template #default="{ row }">
              <span v-if="row.storagePlace">{{ row.storagePlace }}</span>
              <span v-else class="sub">未登记</span>
            </template>
          </el-table-column>
          <el-table-column label="状态 / 去向" min-width="190">
            <template #default="{ row }">
              <el-tag :type="statusType(row.status)" effect="light" round>{{ statusText(row.status) }}</el-tag>
              <div v-if="row.outboundNote" class="sub">出库：{{ row.outboundNote }}</div>
              <div v-if="row.returnAt" class="sub">归还：{{ fmt(row.returnAt) }} · {{ row.returnBy }}</div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="230" fixed="right">
            <template #default="{ row }">
              <el-button size="small" text type="primary" @click="openLedger(row)">登记台账</el-button>
              <el-button v-if="row.status !== 'RETURNED'" size="small" text type="success" @click="registerReturn(row)">归还登记</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!ledgerLoading && !ledgerItems.length" description="暂无招领物品台账" />

        <el-dialog v-model="ledgerDialog" title="失物台账登记" width="460px">
          <el-form label-width="88px">
            <el-form-item label="物品">{{ ledgerForm.title }}</el-form-item>
            <el-form-item label="台账编号">
              <el-input v-model="ledgerForm.ledgerNo" placeholder="如 LF-2026-0001" />
            </el-form-item>
            <el-form-item label="存放位置">
              <el-input v-model="ledgerForm.storagePlace" placeholder="如 图书馆一楼服务台 A 柜" />
            </el-form-item>
            <el-form-item label="出库去向">
              <el-input v-model="ledgerForm.outboundNote" placeholder="如 已交还失主 / 移交保卫处" />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="ledgerDialog = false">取消</el-button>
            <el-button type="primary" :loading="ledgerSaving" @click="saveLedger">保存台账</el-button>
          </template>
        </el-dialog>
      </section>

      <!-- 认领核验 -->
      <section v-if="activeTab === 'claims'" class="card">
        <div class="card-head">
          <div class="card-title">
            <h3>认领核验</h3>
            <span class="card-sub">核对失主身份与物品特征、凭证照片，通过后自动登记归还，防止冒领</span>
          </div>
          <div class="filters">
            <el-radio-group v-model="claimQuery.status" @change="loadClaims">
              <el-radio-button value="PENDING">待核验 {{ claimPending }}</el-radio-button>
              <el-radio-button value="APPROVED">已通过</el-radio-button>
              <el-radio-button value="REJECTED">已驳回</el-radio-button>
              <el-radio-button value="">全部</el-radio-button>
            </el-radio-group>
            <el-button text @click="loadClaims">刷新</el-button>
          </div>
        </div>

        <el-table v-loading="claimLoading" :data="claims" class="table">
          <el-table-column label="被认领物品" min-width="220">
            <template #default="{ row }">
              <div class="cell-line">
                <img v-if="row.itemImage" :src="row.itemImage" class="mini-thumb" :alt="row.itemTitle" />
                <div v-else class="mini-thumb empty">无图</div>
                <div>
                  <div class="title">{{ row.itemTitle || '信息已删除' }}</div>
                  <div class="sub">认领人：{{ row.applicantNickname }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="身份与特征核对" min-width="280">
            <template #default="{ row }">
              <div class="msg-content">{{ row.features }}</div>
              <div class="sub">丢失地点：{{ row.lostPlace || '未填写' }} · 丢失时间：{{ fmt(row.lostTime) }}</div>
              <div class="sub">联系方式：{{ row.contact || '未填写' }}</div>
              <a v-if="row.evidenceUrl" :href="row.evidenceUrl" target="_blank" class="evidence">查看凭证照片</a>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="claimStatusType(row.status)" effect="light" round>{{ claimStatusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="处理留痕" min-width="150">
            <template #default="{ row }">
              <div v-if="row.handledBy" class="sub">{{ row.handledBy }} · {{ fmt(row.handledAt) }}</div>
              <div v-if="row.rejectReason" class="sub reason">理由：{{ row.rejectReason }}</div>
              <span v-if="!row.handledBy" class="sub">待核验</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="210" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 'PENDING'">
                <el-button size="small" type="success" @click="reviewClaim(row, 'APPROVED')">核验通过</el-button>
                <el-button size="small" plain type="danger" @click="reviewClaim(row, 'REJECTED')">驳回</el-button>
              </template>
              <span v-else class="sub">已处理</span>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!claimLoading && !claims.length" description="该状态下暂无认领申请" />
      </section>

      <!-- 举报处理 -->
      <section v-if="activeTab === 'reports'" class="card">
        <div class="card-head">
          <div class="card-title">
            <h3>举报列表</h3>
            <span class="card-sub">同学举报的虚假 / 广告 / 过期信息，核实后可下架信息或忽略举报，结果会通知举报人</span>
          </div>
          <div class="filters">
            <el-radio-group v-model="reportQuery.status" @change="loadReports">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="PENDING">待处理 {{ reportPending }}</el-radio-button>
              <el-radio-button value="HANDLED">已下架</el-radio-button>
              <el-radio-button value="IGNORED">已忽略</el-radio-button>
            </el-radio-group>
            <el-button text @click="loadReports">刷新</el-button>
          </div>
        </div>

        <el-table v-loading="reportLoading" :data="reports" class="table">
          <el-table-column label="被举报信息" min-width="230">
            <template #default="{ row }">
              <div class="cell-line">
                <img v-if="row.itemImage" :src="row.itemImage" class="mini-thumb" :alt="row.itemTitle" />
                <div>
                  <div class="title">{{ row.itemTitle || '信息已删除' }}</div>
                  <div class="sub">发布人：{{ row.itemOwner || '-' }} · 当前状态：{{ statusText(row.itemStatus) }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="举报原因" min-width="240">
            <template #default="{ row }">
              <div class="msg-content">{{ row.reason }}</div>
              <div class="sub">举报人：{{ row.reporterNickname }} · {{ fmt(row.createdAt) }}</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="reportStatusType(row.status)" effect="light" round>{{ reportStatusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="处理留痕" min-width="170">
            <template #default="{ row }">
              <template v-if="row.handledBy">
                <div class="sub">{{ row.handledBy }} · {{ fmt(row.handledAt) }}</div>
                <div class="sub">{{ row.handleNote }}</div>
              </template>
              <span v-else class="sub">待处理</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="230" fixed="right">
            <template #default="{ row }">
              <template v-if="row.status === 'PENDING'">
                <el-button size="small" type="warning" @click="handleReport(row, 'OFFLINE')">核实并下架</el-button>
                <el-button size="small" plain @click="handleReport(row, 'IGNORE')">忽略</el-button>
              </template>
              <span v-else class="sub">已处理</span>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!reportLoading && !reports.length" description="暂无举报记录" />
      </section>

      <!-- 用户管理 -->
      <section v-if="activeTab === 'users'" class="card">
        <div class="card-head">
          <div class="card-title">
            <h3>账号列表</h3>
            <span class="card-sub">共 {{ userTotal }} 个账号（含管理员）</span>
          </div>
          <div class="filters">
            <el-input
              v-model="userQuery.keyword"
              placeholder="用户名 / 昵称 / 手机号"
              clearable
              class="w240"
              @keyup.enter="searchUsers"
            />
            <el-button type="primary" @click="searchUsers">查询</el-button>
          </div>
        </div>

        <el-table v-loading="userLoading" :data="users" class="table">
          <el-table-column label="账号" min-width="200">
            <template #default="{ row }">
              <div class="cell-item">
                <div class="avatar sm">{{ (row.nickname || row.username).slice(0, 1) }}</div>
                <div class="cell-text">
                  <div class="title">{{ row.nickname }}</div>
                  <div class="sub">{{ row.username }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="手机号" width="140">
            <template #default="{ row }">{{ row.phone || '—' }}</template>
          </el-table-column>
          <el-table-column label="角色" width="96">
            <template #default="{ row }">
              <el-tag :type="row.role === 'ADMIN' ? 'warning' : 'info'" effect="plain" round>
                {{ row.role === 'ADMIN' ? '管理员' : '学生' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="账号状态" width="110">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'danger'" effect="light" round>
                {{ row.enabled ? '正常' : '已禁用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="注册时间" width="146">
            <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button
                size="small"
                :type="row.enabled ? 'danger' : 'success'"
                plain
                :disabled="row.id === currentUserId"
                @click="toggleUser(row)"
              >
                {{ row.enabled ? '禁用' : '解禁' }}
              </el-button>
              <el-button size="small" plain type="primary" @click="resetPassword(row)">重置密码</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!userLoading && !users.length" description="没有符合条件的账号" />
      </section>

      <!-- 数据看板 -->
      <section v-if="activeTab === 'dashboard'" class="dash">
        <div class="ops-kpis">
          <div class="ops-kpi">
            <span class="ops-label">认领成功率</span>
            <span class="ops-num">{{ extra.claimRate }}%</span>
            <span class="ops-foot">通过 {{ extra.claimApproved }} / 共 {{ extra.claimTotal }} 次申请</span>
          </div>
          <div class="ops-kpi">
            <span class="ops-label">平均审核时效</span>
            <span class="ops-num">{{ extra.avgAuditHours }}<em>h</em></span>
            <span class="ops-foot">信息提交到审核完成的平均耗时</span>
          </div>
          <div class="ops-kpi">
            <span class="ops-label">在库保管物品</span>
            <span class="ops-num">{{ extra.storageCount }}</span>
            <span class="ops-foot">已归还 {{ extra.returnedCount }} 件</span>
          </div>
        </div>
        <div class="charts">
          <div class="card chart-card">
            <h3>各分类信息占比</h3>
            <div ref="pieRef" class="chart"></div>
          </div>
          <div class="card chart-card">
            <h3>近 7 天发布趋势</h3>
            <div ref="lineRef" class="chart"></div>
          </div>
          <div class="card chart-card">
            <h3>高发地点 Top5</h3>
            <div ref="locationRef" class="chart"></div>
          </div>
          <div class="card chart-card">
            <h3>高发时段分布</h3>
            <div ref="hourRef" class="chart"></div>
          </div>
          <div class="card chart-card wide">
            <h3>信息状态分布</h3>
            <div ref="barRef" class="chart short"></div>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import { statsApi, adminApi, claimApi } from '../api'
import { isAdmin, logout, userStore } from '../store/user'

const activeTab = ref('items')
const route = useRoute()
const router = useRouter()
const currentUserId = userStore.user?.id ?? null
const refreshing = ref(false)

const navs = computed(() => [
  {
    name: 'items',
    label: '商品管理',
    desc: '审核上架、下架违规信息与直接修改商品信息（下架后需发布者重新提交）',
    badge: pendingCount.value || '',
    icon: 'M12 3 3 7v10l9 4 9-4V7l-9-4Z M3 7l9 4 9-4 M12 11v10'
  },
  {
    name: 'ledger',
    label: '失物台账',
    desc: '把拾获物品入库建账：编号、拍照、存放位置与出库去向',
    badge: '',
    icon: 'M5 4h11l3 3v13H5V4Z M8.5 9h6 M8.5 12.5h6 M8.5 16h3'
  },
  {
    name: 'claims',
    label: '认领核验',
    desc: '核验失主身份与物品特征，通过后登记归还，防止冒领',
    badge: claimPending.value || '',
    icon: 'M12 3 4 6.5v5c0 4.4 3.2 8.1 8 9.5 4.8-1.4 8-5.1 8-9.5v-5L12 3Z M9 12l2.2 2.2L15.5 10'
  },
  {
    name: 'messages',
    label: '留言管理',
    desc: '查看全量留言、审核通过后才公开、可删除违规留言',
    badge: pendingMessages.value.length || '',
    icon: 'M4 5h16v11H8l-4 4V5Z M8.5 9.5h7 M8.5 12.5h4'
  },
  {
    name: 'reports',
    label: '举报处理',
    desc: '核实同学举报的虚假 / 广告信息，可直接下架并通知举报人',
    badge: reportPending.value || '',
    icon: 'M12 3 2.5 20h19L12 3Z M12 9v5 M12 17h.01'
  },
  { name: 'users', label: '用户管理', desc: '查看注册用户、禁用解禁与重置密码', icon: 'M15.5 8.5a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0Z M4.5 20c0-3.3 3.4-5 7.5-5s7.5 1.7 7.5 5', badge: '' },
  { name: 'dashboard', label: '数据看板', desc: '分类占比、发布趋势与状态分布', badge: '', icon: 'M4 19V5 M4 19h16 M8 16v-4 M13 16V8 M18 16v-7' }
])

const currentNav = computed(() => navs.value.find((n) => n.name === activeTab.value) || navs.value[0])

/* ---------------- 商品管理（含审核） ---------------- */
const pendingCount = ref(0)
const totalAll = ref(0)
const allItems = ref([])
const allTotal = ref(0)
const allPage = ref(1)
const allSize = 10
const allLoading = ref(false)
const allQuery = reactive({ status: '', keyword: '' })

/* ---------------- 留言审核 ---------------- */
const messages = ref([])
const pendingMessages = ref([])
const messageLoading = ref(false)
const messageQuery = reactive({ status: 'PENDING', keyword: '' })

/* ---------------- 举报处理 ---------------- */
const reports = ref([])
const reportPending = ref(0)
const reportLoading = ref(false)
const reportQuery = reactive({ status: 'PENDING' })

/* ---------------- 用户管理 ---------------- */
const users = ref([])
const userTotal = ref(0)
const userLoading = ref(false)
const userQuery = reactive({ keyword: '' })

/* ---------------- 数据看板 ---------------- */
const stats = reactive({
  total: 0,
  lostCount: 0,
  foundCount: 0,
  returnedCount: 0,
  pendingCount: 0,
  userCount: 0,
  pendingMessageCount: 0,
  categoryStats: [],
  trend: [],
  statusStats: []
})

const pieRef = ref(null)
const lineRef = ref(null)
const barRef = ref(null)
const locationRef = ref(null)
const hourRef = ref(null)
let pieChart = null
let lineChart = null
let barChart = null
let locationChart = null
let hourChart = null

/** 基础数据统计（认领成功率 / 审核时效 / 高发地点时段） */
const extra = reactive({
  claimTotal: 0,
  claimApproved: 0,
  claimRate: 0,
  avgAuditHours: 0,
  storageCount: 0,
  returnedCount: 0,
  topLocations: [],
  hourStats: []
})

/* 认领核验 */
const claimPending = ref(0)
const claimLoading = ref(false)
const claims = ref([])
const claimQuery = reactive({ status: 'PENDING' })

/* 失物台账 */
const ledgerLoading = ref(false)
const ledgerItems = ref([])
const ledgerStatus = ref('PUBLISHED')
const ledgerDialog = ref(false)
const ledgerSaving = ref(false)
const ledgerForm = reactive({ id: null, title: '', ledgerNo: '', storagePlace: '', outboundNote: '' })

function claimStatusText(s) {
  return { PENDING: '待核验', APPROVED: '已通过', REJECTED: '已驳回', CANCELED: '已撤回' }[s] || s
}

function claimStatusType(s) {
  return { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger', CANCELED: 'info' }[s] || 'info'
}

async function loadClaims() {
  claimLoading.value = true
  try {
    const data = await adminApi.claims({ status: claimQuery.status || undefined, page: 1, size: 50 })
    claims.value = data.list || []
    if (claimQuery.status === 'PENDING') claimPending.value = data.total
  } catch (e) {
    claims.value = []
  } finally {
    claimLoading.value = false
  }
}

/** 核验认领：通过 → 信息归还原主；驳回 → 需填写理由，都通知申请人 */
async function reviewClaim(row, status) {
  try {
    let reason = ''
    if (status === 'REJECTED') {
      const r = await ElMessageBox.prompt('请填写驳回理由（如凭证与实物不符），申请人会收到通知', '驳回归还核验', {
        confirmButtonText: '确定驳回',
        cancelButtonText: '取消',
        inputPlaceholder: '例如：凭证照片无法证明物品归属'
      })
      reason = r.value
    } else {
      await ElMessageBox.confirm(
        `确认「${row.applicantNickname}」是该物品的失主？通过后信息将登记为已归还，其他待审申请自动关闭。`,
        '核验通过',
        { type: 'warning', confirmButtonText: '确认归还', cancelButtonText: '取消' }
      )
    }
    await claimApi.review(row.id, status, reason)
    ElMessage.success(status === 'APPROVED' ? '核验通过，已登记归还' : '已驳回该认领申请')
    loadClaims()
    loadStats()
    loadPendingCount()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

async function loadLedger() {
  ledgerLoading.value = true
  try {
    const data = await adminApi.items({
      status: ledgerStatus.value || undefined,
      page: 1,
      size: 100
    })
    ledgerItems.value = (data.list || []).filter((i) => i.type === 'FOUND')
  } catch (e) {
    ledgerItems.value = []
  } finally {
    ledgerLoading.value = false
  }
}

function openLedger(row) {
  ledgerForm.id = row.id
  ledgerForm.title = row.title
  ledgerForm.ledgerNo = row.ledgerNo || ''
  ledgerForm.storagePlace = row.storagePlace || ''
  ledgerForm.outboundNote = row.outboundNote || ''
  ledgerDialog.value = true
}

async function saveLedger() {
  ledgerSaving.value = true
  try {
    await adminApi.ledger(ledgerForm.id, {
      ledgerNo: ledgerForm.ledgerNo,
      storagePlace: ledgerForm.storagePlace,
      outboundNote: ledgerForm.outboundNote
    })
    ElMessage.success('台账已保存')
    ledgerDialog.value = false
    loadLedger()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    ledgerSaving.value = false
  }
}

/** 归还登记：管理员核验后登记归还，记录经办人与备注 */
async function registerReturn(row) {
  try {
    const { value } = await ElMessageBox.prompt(
      `登记「${row.title}」已归还失主，请填写交接备注（凭证核验情况、交给谁等）`,
      '归还登记',
      { confirmButtonText: '确认归还', cancelButtonText: '取消', inputPlaceholder: '例如：学生证核对无误，本人签字领走' }
    )
    await adminApi.registerReturn(row.id, value)
    ElMessage.success('已登记归还')
    loadLedger()
    if (allItems.value.length) searchAll()
    loadStats()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

/** 管理员删除违规留言 */
async function deleteMessage(row) {
  try {
    await ElMessageBox.confirm('确定删除这条留言？删除后留言人会在站内通知中看到提示。', '删除留言', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await adminApi.deleteMessage(row.id)
    ElMessage.success('留言已删除')
    loadMessages()
    loadPendingCount()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

function fmt(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

/** 已下架信息保留 7 天，到期后由后端自动清理，这里给出剩余时间提示 */
function rejectLeft(row) {
  if (!row.auditAt) return '下架满 7 天后自动清理'
  const keepMs = 7 * 24 * 3600 * 1000
  const left = new Date(row.auditAt.replace('T', ' ').replace(/-/g, '/')).getTime() + keepMs - Date.now()
  if (left <= 0) return '即将自动清理'
  const days = Math.floor(left / 86400000)
  const hours = Math.floor((left % 86400000) / 3600000)
  return days > 0 ? `下架满 7 天自动清理 · 剩余 ${days} 天` : `下架满 7 天自动清理 · 剩余 ${hours} 小时`
}

function statusText(status) {
  return { PENDING: '待审核', PUBLISHED: '已通过', REJECTED: '已下架', RETURNED: '已归还' }[status] || status
}

function statusType(status) {
  return { PENDING: 'warning', PUBLISHED: 'success', REJECTED: 'info', RETURNED: 'primary' }[status] || 'info'
}

async function loadPendingCount() {
  try {
    const [pending, all] = await Promise.all([
      adminApi.items({ status: 'PENDING', page: 1, size: 1 }),
      adminApi.items({ page: 1, size: 1 })
    ])
    pendingCount.value = pending.total
    totalAll.value = all.total
  } catch (e) {
    pendingCount.value = 0
    totalAll.value = 0
  }
}

function onlyPending() {
  allQuery.status = allQuery.status === 'PENDING' ? '' : 'PENDING'
  allQuery.keyword = ''
  searchAll(1)
}

async function searchAll(page = allPage.value) {
  allLoading.value = true
  allPage.value = page
  try {
    const data = await adminApi.items({
      status: allQuery.status || undefined,
      keyword: allQuery.keyword || undefined,
      page,
      size: allSize
    })
    allItems.value = data.list
    allTotal.value = data.total
  } catch (e) {
    allItems.value = []
    ElMessage.error(e.message)
  } finally {
    allLoading.value = false
  }
}

/** 手动清理下架超过保留期（7 天）的信息，后端每天凌晨 3 点也会自动执行 */
async function cleanExpired() {
  try {
    await ElMessageBox.confirm('将彻底删除下架已满 7 天的信息（含留言、认领、收藏与举报记录），确定继续？', '清理超期下架信息', {
      type: 'warning',
      confirmButtonText: '开始清理',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  const count = await adminApi.cleanupExpired()
  ElMessage.success(count > 0 ? `已清理 ${count} 条超期信息` : '暂无超期的下架信息')
  await refreshAll()
}

async function fetchMessages(status, keyword) {
  const data = await adminApi.messages({
    status: status || undefined,
    keyword: keyword || undefined,
    page: 1,
    size: 50
  })
  return data.list || []
}

async function loadMessages() {
  messageLoading.value = true
  try {
    messages.value = await fetchMessages(messageQuery.status, messageQuery.keyword)
    pendingMessages.value = messageQuery.status === 'PENDING' && !messageQuery.keyword
      ? messages.value
      : await fetchMessages('PENDING')
  } catch (e) {
    messages.value = []
    ElMessage.error(e.message)
  } finally {
    messageLoading.value = false
  }
}

/* ---------------- 举报处理 ---------------- */
function reportStatusText(s) {
  return { PENDING: '待处理', HANDLED: '已下架', IGNORED: '已忽略' }[s] || s
}

function reportStatusType(s) {
  return { PENDING: 'warning', HANDLED: 'danger', IGNORED: 'info' }[s] || 'info'
}

async function loadReports() {
  reportLoading.value = true
  try {
    const data = await adminApi.reports({ status: reportQuery.status || undefined, page: 1, size: 20 })
    reports.value = data.list
    if (reportQuery.status === 'PENDING') reportPending.value = data.total
  } catch (e) {
    reports.value = []
  } finally {
    reportLoading.value = false
  }
  try {
    const c = await adminApi.reportPendingCount()
    reportPending.value = c.count
  } catch (e) {
    /* 角标失败不影响列表 */
  }
}

/** 处理举报：核实并下架 / 忽略 */
async function handleReport(row, action) {
  const offline = action === 'OFFLINE'
  try {
    const { value } = await ElMessageBox.prompt(
      offline
        ? '确认核实违规并下架该信息？发布者需修改后重新提交审核，举报人会收到处理结果。'
        : '确认忽略这条举报？请填写核查说明，举报人会看到该说明。',
      offline ? '核实并下架' : '忽略举报',
      {
        confirmButtonText: offline ? '确认下架' : '确认忽略',
        cancelButtonText: '取消',
        inputPlaceholder: offline ? '例如：信息为广告，联系方式与实际不符' : '例如：经核实信息真实有效'
      }
    )
    await adminApi.handleReport(row.id, action, value)
    ElMessage.success(offline ? '信息已下架，已通知举报人' : '已忽略该举报')
    loadReports()
    loadPendingCount()
    searchAll(1)
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '处理失败')
  }
}

async function searchUsers() {
  userLoading.value = true
  try {
    const data = await adminApi.users({ keyword: userQuery.keyword || undefined, page: 1, size: 50 })
    users.value = data.list
    userTotal.value = data.total
  } catch (e) {
    users.value = []
    ElMessage.error(e.message)
  } finally {
    userLoading.value = false
  }
}

async function reviewMessage(row, status) {
  try {
    let reason = null
    if (status === 'REJECTED') {
      const { value } = await ElMessageBox.prompt(
        status === 'REJECTED' && row.status === 'PUBLISHED' ? '下架后该留言将从详情页移除，可填写说明' : '请填写驳回理由，留言人可见该说明',
        row.status === 'PUBLISHED' ? '下架留言' : '驳回留言',
        { confirmButtonText: '确定', cancelButtonText: '取消', inputPlaceholder: '例如：与认领无关的内容' }
      )
      reason = value
    }
    await adminApi.reviewMessage(row.id, status, reason)
    ElMessage.success(status === 'PUBLISHED' ? '留言已通过，详情页可见' : '留言已下架，仅留言人可见')
    loadMessages()
    loadStats()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

async function loadStats() {
  try {
    const [data, ext] = await Promise.all([
      statsApi.overview(),
      adminApi.statsExtra().catch(() => null)
    ])
    Object.assign(stats, data)
    if (ext) Object.assign(extra, ext)
    await nextTick()
    renderCharts()
    // 数据晚于图表初始化到达时，补一次渲染，避免饼图空白
    if (activeTab.value === 'dashboard') {
      setTimeout(() => {
        renderCharts()
        handleResize()
      }, 80)
    }
  } catch (e) {
    /* 看板数据失败不影响主流程 */
  }
}

function renderCharts() {
  if (activeTab.value !== 'dashboard') return

  // 饼图显式指定画布尺寸，避免容器刚显示时宽度为 0 导致扇形不可见
  if (!pieChart && pieRef.value) {
    pieChart = echarts.init(pieRef.value, null, {
      renderer: 'canvas',
      width: pieRef.value.clientWidth || 480,
      height: pieRef.value.clientHeight || 300
    })
  }
  if (!lineChart && lineRef.value?.clientWidth) lineChart = echarts.init(lineRef.value, null, { renderer: 'svg' })
  if (!barChart && barRef.value?.clientWidth) barChart = echarts.init(barRef.value, null, { renderer: 'svg' })
  if (!locationChart && locationRef.value?.clientWidth) locationChart = echarts.init(locationRef.value, null, { renderer: 'svg' })
  if (!hourChart && hourRef.value?.clientWidth) hourChart = echarts.init(hourRef.value, null, { renderer: 'svg' })

  locationChart?.setOption({
    animation: false,
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 8, right: 28, top: 16, bottom: 8, containLabel: true },
    xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f2f7' } } },
    yAxis: {
      type: 'category',
      inverse: true,
      data: extra.topLocations.map((l) => (l.name.length > 12 ? l.name.slice(0, 12) + '…' : l.name)),
      axisLine: { lineStyle: { color: '#e6eaf2' } },
      axisLabel: { color: '#7a86a0', fontSize: 11 }
    },
    series: [
      {
        type: 'bar',
        barWidth: 14,
        data: extra.topLocations.map((l) => l.value),
        itemStyle: {
          borderRadius: [0, 7, 7, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#2f6ef2' },
            { offset: 1, color: '#6ea8ff' }
          ])
        },
        label: { show: true, position: 'right', color: '#7a86a0', fontSize: 11 }
      }
    ]
  })

  hourChart?.setOption({
    animation: false,
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 26, bottom: 28 },
    xAxis: { type: 'category', data: extra.hourStats.map((h) => h.name), axisLine: { lineStyle: { color: '#e6eaf2' } }, axisLabel: { fontSize: 11 } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f2f7' } } },
    series: [
      {
        type: 'bar',
        barWidth: 30,
        data: extra.hourStats.map((h) => h.value),
        itemStyle: {
          borderRadius: [8, 8, 0, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#ffb64d' },
            { offset: 1, color: '#f7852c' }
          ])
        }
      }
    ]
  })

  pieChart?.setOption({
    animation: false,
    tooltip: { trigger: 'item', formatter: '{b}：{c} 条（{d}%）' },
    legend: { orient: 'vertical', right: 10, top: 'center', icon: 'circle', itemHeight: 8 },
    series: [
      {
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['32%', '50%'],
        itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 3 },
        label: { show: false },
        data: stats.categoryStats.map((c) => ({ name: c.name, value: c.value }))
      }
    ]
  })

  lineChart?.setOption({
    animation: false,
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 26, bottom: 28 },
    xAxis: { type: 'category', data: stats.trend.map((t) => t.name), boundaryGap: false, axisLine: { lineStyle: { color: '#e6eaf2' } } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f2f7' } } },
    series: [
      {
        type: 'line',
        smooth: true,
        symbolSize: 8,
        data: stats.trend.map((t) => t.value),
        lineStyle: { width: 3, color: '#2f6ef2' },
        itemStyle: { color: '#2f6ef2' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(47,110,242,0.30)' },
            { offset: 1, color: 'rgba(47,110,242,0.02)' }
          ])
        }
      }
    ]
  })

  barChart?.setOption({
    animation: false,
    tooltip: { trigger: 'axis' },
    grid: { left: 44, right: 20, top: 26, bottom: 28 },
    xAxis: { type: 'category', data: stats.statusStats.map((s) => (s.name === '已驳回' ? '已下架' : s.name)), axisLine: { lineStyle: { color: '#e6eaf2' } } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f2f7' } } },
    series: [
      {
        type: 'bar',
        barWidth: 44,
        data: stats.statusStats.map((s) => s.value),
        itemStyle: {
          borderRadius: [8, 8, 0, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#38c9c1' },
            { offset: 1, color: '#2f6ef2' }
          ])
        }
      }
    ]
  })

  requestAnimationFrame(() => {
    handleResize()
    // 面板刚显示时容器可能仍为 0 宽，再补一次延迟 resize 确保图表铺满
    setTimeout(handleResize, 220)
  })
}

/* ---------------- 信息审核动作 ---------------- */
async function approveItem(row) {
  try {
    await adminApi.auditItem(row.id, 'PUBLISHED')
    ElMessage.success('审核通过，已展示到首页')
    refreshAfterAudit()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function rejectItem(row) {
  try {
    const { value } = await ElMessageBox.prompt('请填写驳回理由，发布者可以看到该说明', '驳回信息', {
      confirmButtonText: '确定驳回',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：图片模糊，请重新拍摄后提交'
    })
    await adminApi.auditItem(row.id, 'REJECTED', value)
    ElMessage.success('已驳回该信息')
    refreshAfterAudit()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

/** 下架：直接从首页移除且不可由管理员再上架，需发布者修改后重新提交审核 */
async function offlineItem(row) {
  try {
    const { value } = await ElMessageBox.prompt(
      '下架后该信息将从首页移除，且管理员不能直接恢复上架；需发布者修改后重新提交、重新审核通过才会再次展示。请填写下架理由：',
      '下架信息',
      { confirmButtonText: '确定下架', cancelButtonText: '取消', inputPlaceholder: '例如：内容与实物不符，已被举报' }
    )
    await adminApi.auditItem(row.id, 'REJECTED', value)
    ElMessage.success('已下架该信息')
    refreshAfterAudit()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

function refreshAfterAudit() {
  loadPendingCount()
  if (allItems.value.length) searchAll()
  loadMessages()
  loadStats()
}

function openItem(row) {
  const url = router.resolve(`/item/${row.id}`).href
  window.open(url, '_blank')
}

/** 管理员直接编辑商品：复用发布页编辑模式，保存后保持原审核状态 */
function editItem(row) {
  router.push({ path: '/publish', query: { id: row.id } })
}

/* ---------------- 用户管理动作 ---------------- */
async function toggleUser(row) {
  try {
    const action = row.enabled ? '禁用' : '解禁'
    await ElMessageBox.confirm(`确定${action}账号「${row.username}」？`, `${action}账号`, {
      confirmButtonText: `确定${action}`,
      cancelButtonText: '取消',
      type: 'warning'
    })
    await adminApi.setUserEnabled(row.id, !row.enabled)
    ElMessage.success(`账号已${action}`)
    searchUsers()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

async function resetPassword(row) {
  try {
    await ElMessageBox.confirm(`将「${row.username}」的密码重置为 123456？`, '重置密码', {
      confirmButtonText: '确定重置',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const username = await adminApi.resetUserPassword(row.id)
    ElMessage.success(`账号 ${username} 的密码已重置为 123456`)
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

function doLogout() {
  logout()
  router.push('/login')
}

async function refreshAll() {
  refreshing.value = true
  try {
    await Promise.all([
      loadPendingCount(),
      loadMessages(),
      loadStats(),
      activeTab.value === 'items' ? searchAll() : Promise.resolve(),
      activeTab.value === 'users' ? searchUsers() : Promise.resolve(),
      activeTab.value === 'reports' ? loadReports() : Promise.resolve(),
      activeTab.value === 'ledger' ? loadLedger() : Promise.resolve(),
      activeTab.value === 'claims' ? loadClaims() : Promise.resolve()
    ])
    ElMessage.success('数据已刷新')
  } finally {
    refreshing.value = false
  }
}

function handleResize() {
  pieChart?.resize()
  lineChart?.resize()
  barChart?.resize()
}

watch(activeTab, async (value) => {
  if (value === 'items' && !allItems.value.length) searchAll(1)
  if (value === 'users' && !users.value.length) searchUsers()
  if (value === 'messages' && !messages.value.length) loadMessages()
  if (value === 'reports') loadReports()
  if (value === 'ledger') loadLedger()
  if (value === 'claims') loadClaims()
  if (value === 'dashboard') {
    await nextTick()
    // 面板刚显示时容器尺寸可能为 0，先销毁旧实例再重建
    pieChart?.dispose()
    lineChart?.dispose()
    barChart?.dispose()
    locationChart?.dispose()
    hourChart?.dispose()
    pieChart = null
    lineChart = null
    barChart = null
    locationChart = null
    hourChart = null
    loadStats()
    setTimeout(() => {
      renderCharts()
      handleResize()
    }, 120)
    setTimeout(() => {
      if (!pieChart || !lineChart || !barChart) renderCharts()
      handleResize()
    }, 450)
  }
})

onMounted(() => {
  loadPendingCount()
  loadMessages()
  loadStats()
  searchAll(1)
  const tab = route.query.tab
  if (tab === 'audit') {
    activeTab.value = 'items'
    allQuery.status = 'PENDING'
    searchAll(1)
  } else if (['items', 'messages', 'users', 'dashboard', 'reports', 'ledger', 'claims', 'all'].includes(String(tab))) {
    activeTab.value = tab === 'all' ? 'items' : String(tab)
  }
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  pieChart?.dispose()
  lineChart?.dispose()
  barChart?.dispose()
  locationChart?.dispose()
  hourChart?.dispose()
})

// 只有管理员能进入该页面，路由守卫之外的兜底
if (!isAdmin()) router.replace('/login')
</script>

<style scoped>
.admin {
  position: relative;
  display: flex;
  min-height: 100vh;
  background: var(--bg);
  align-items: flex-start;
}
/* 深色侧栏底色铺满整页高度，右侧内容再长左栏也不会“短一截” */
.admin::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 232px;
  background: linear-gradient(180deg, #1c2c52 0%, #16213d 100%);
  z-index: 0;
}

/* ---------- 侧边栏 ---------- */
.side {
  position: relative;
  align-self: stretch;
  width: 232px;
  flex: none;
  min-height: 100vh;
  padding: 22px 16px;
  background: transparent;
  display: flex;
  flex-direction: column;
  gap: 22px;
  z-index: 1;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 6px;
}
.logo {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: linear-gradient(135deg, #4d8bff, #2f6ef2);
  color: #fff;
  font-weight: 800;
  font-size: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 16px rgba(47, 110, 242, 0.45);
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}
.brand-text strong {
  color: #fff;
  font-size: 14.5px;
}
.brand-text span {
  color: rgba(255, 255, 255, 0.5);
  font-size: 12px;
}
.nav {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 12px;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: rgba(255, 255, 255, 0.72);
  font-size: 14px;
  cursor: pointer;
  text-align: left;
  transition: all 0.18s;
}
.nav-item:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}
.nav-item.active {
  background: linear-gradient(135deg, #2f6ef2, #4d8bff);
  color: #fff;
  box-shadow: 0 8px 18px rgba(47, 110, 242, 0.35);
}
.nav-item .ico {
  width: 18px;
  height: 18px;
  flex: none;
}
.nav-text {
  flex: 1;
}
.nav-badge {
  font-style: normal;
  font-size: 11.5px;
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 10px;
  background: #ffb020;
  color: #4a2c00;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}
.side-foot {
  margin-top: auto;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  padding-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.who {
  display: flex;
  align-items: center;
  gap: 10px;
}
.avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(135deg, #ffb020, #ff8a3d);
  color: #fff;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.avatar.sm {
  width: 32px;
  height: 32px;
  font-size: 13px;
}
.who-text {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
  min-width: 0;
}
.who-text strong {
  color: #fff;
  font-size: 13.5px;
}
.who-text span {
  color: rgba(255, 255, 255, 0.45);
  font-size: 12px;
}
.side-links {
  display: flex;
  gap: 14px;
  font-size: 12.5px;
  padding-left: 2px;
}
.side-links a {
  color: rgba(255, 255, 255, 0.6);
  cursor: pointer;
}
.side-links a:hover {
  color: #fff;
}
.side-links a.danger:hover {
  color: #ff8a8a;
}

/* ---------- 主区 ---------- */
.main {
  position: relative;
  z-index: 1;
  flex: 1;
  min-width: 0;
  padding: 24px 28px 40px;
}
.topbar {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 18px;
}
.topbar h2 {
  font-size: 22px;
  margin-bottom: 4px;
}
.topbar p {
  font-size: 13px;
  color: var(--gray);
}
.kpis {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}
.kpi {
  background: #fff;
  border-radius: 14px;
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  box-shadow: 0 8px 22px rgba(28, 45, 90, 0.06);
  border-left: 3px solid var(--primary);
}
.kpi.warn {
  border-left-color: #ffb020;
}
.kpi.ok {
  border-left-color: var(--teal);
}
.kpi-label {
  font-size: 12.5px;
  color: var(--gray);
}
.kpi-num {
  font-size: 28px;
  font-weight: 800;
  color: var(--text);
  line-height: 1;
}
.kpi.warn .kpi-num {
  color: #e8930c;
}
.kpi.ok .kpi-num {
  color: var(--teal);
}
.kpi-foot {
  font-size: 12px;
  color: #a6aec0;
}
.card {
  background: #fff;
  border-radius: 16px;
  padding: 18px 20px 20px;
  box-shadow: 0 8px 22px rgba(28, 45, 90, 0.06);
}
.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
.card-title h3 {
  font-size: 16px;
  margin-bottom: 4px;
}
.card-sub {
  font-size: 12.5px;
  color: var(--gray);
}
.filters {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.w150 {
  width: 130px;
}
.w240 {
  width: 220px;
}
.table {
  margin-top: 4px;
}
.cell-item {
  display: flex;
  align-items: center;
  gap: 12px;
}
.cell-text {
  min-width: 0;
}
.thumb {
  width: 54px;
  height: 42px;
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
  font-size: 13.5px;
}
.sub {
  font-size: 12px;
  color: #98a1b3;
  margin-top: 2px;
}
.msg-content {
  font-size: 13px;
  color: #3b4457;
  line-height: 1.6;
}
.cell-line {
  display: flex;
  align-items: center;
  gap: 10px;
}
.mini-thumb {
  width: 46px;
  height: 40px;
  border-radius: 9px;
  object-fit: cover;
  flex: none;
}
.reason {
  font-size: 12px;
  color: #d9534f;
  margin-top: 2px;
}
.wait-tip {
  display: inline-block;
  font-size: 12px;
  color: #98a1b3;
  background: #f5f7fb;
  border: 1px dashed #dfe5f1;
  border-radius: 8px;
  padding: 3px 8px;
  margin-left: 6px;
}
.wait-sub {
  font-size: 11.5px;
  color: #b0b8c7;
  margin-top: 4px;
}
.claim-by {
  font-size: 12px;
  color: #7a86a0;
  margin-left: 8px;
}
.w200 {
  width: 200px;
}
.mini-thumb.empty {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  color: #b6bfd0;
  background: #f3f5fa;
}
.ledger-no {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12.5px;
  color: #2f6ef2;
  background: #eef3ff;
  border-radius: 6px;
  padding: 2px 7px;
}
.evidence {
  display: inline-block;
  margin-top: 3px;
  font-size: 12px;
  color: #2f6ef2;
}
/* 基础数据统计指标条 */
.ops-kpis {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  margin-bottom: 16px;
}
.ops-kpi {
  background: #fff;
  border: 1px solid #eef1f7;
  border-radius: 14px;
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  box-shadow: 0 1px 2px rgba(20, 35, 70, 0.03);
}
.ops-label {
  font-size: 12.5px;
  color: #8892a6;
}
.ops-num {
  font-size: 26px;
  font-weight: 700;
  color: #1c2c52;
  letter-spacing: 0.5px;
}
.ops-num em {
  font-size: 13px;
  font-style: normal;
  color: #8892a6;
  margin-left: 2px;
}
.ops-foot {
  font-size: 11.5px;
  color: #a6afc0;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

/* ---------- 看板 ---------- */
.charts {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}
.chart-card.wide {
  grid-column: 1 / -1;
}
.chart-card h3 {
  font-size: 15px;
  margin-bottom: 8px;
}
.chart {
  width: 100%;
  height: 300px;
}
.chart.short {
  height: 230px;
}

@media (max-width: 1200px) {
  .kpis {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .charts {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 900px) {
  .side {
    width: 76px;
    padding: 18px 10px;
  }
  .brand-text,
  .nav-text,
  .who-text,
  .side-links {
    display: none;
  }
  .nav-item {
    justify-content: center;
  }
  .main {
    padding: 18px 14px 30px;
  }
}
</style>
