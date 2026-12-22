<template>
  <div class="page">
    <div class="container profile-grid" v-loading="loading">
      <aside class="side-card">
        <div class="avatar">{{ (profile.nickname || profile.username || '?').slice(0, 1) }}</div>
        <div class="nick">{{ profile.nickname || profile.username }}</div>
        <div class="uname">@{{ profile.username }}</div>
        <el-tag v-if="profile.role === 'ADMIN'" type="danger" effect="dark" size="small">管理员</el-tag>
        <div class="stats">
          <div class="stat">
            <b>{{ profile.itemCount || 0 }}</b>
            <span>发布信息</span>
          </div>
          <div class="divider"></div>
          <div class="stat">
            <b>{{ profile.claimCount || 0 }}</b>
            <span>认领申请</span>
          </div>
        </div>
        <div class="meta">注册于 {{ (profile.createdAt || '').replace('T', ' ').slice(0, 10) }}</div>
        <div class="meta">手机号：{{ profile.phone || '未填写' }}</div>
        <el-button class="side-btn" @click="router.push('/my')">查看我的发布</el-button>
      </aside>

      <section class="main-card">
        <el-tabs v-model="tab">
          <el-tab-pane label="基本资料" name="info">
            <el-form :model="form" label-width="88px" class="form">
              <el-form-item label="用户名">
                <el-input :model-value="profile.username" disabled />
                <div class="tip">用户名用于登录，不可修改</div>
              </el-form-item>
              <el-form-item label="昵称" required>
                <el-input v-model="form.nickname" maxlength="32" show-word-limit placeholder="展示在留言与认领申请中" />
              </el-form-item>
              <el-form-item label="手机号">
                <el-input v-model="form.phone" maxlength="16" placeholder="方便失主或拾到者联系（选填）" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="saving" @click="saveProfile">保存修改</el-button>
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <el-tab-pane label="修改密码" name="pwd">
            <el-form :model="pwd" :rules="pwdRules" ref="pwdRef" label-width="88px" class="form">
              <el-form-item label="原密码" prop="oldPassword">
                <el-input v-model="pwd.oldPassword" type="password" show-password autocomplete="current-password" />
              </el-form-item>
              <el-form-item label="新密码" prop="newPassword">
                <el-input v-model="pwd.newPassword" type="password" show-password autocomplete="new-password" />
              </el-form-item>
              <el-form-item label="确认密码" prop="confirm">
                <el-input v-model="pwd.confirm" type="password" show-password autocomplete="new-password" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="changing" @click="changePassword">确认修改</el-button>
                <el-button @click="resetPwd">重置</el-button>
              </el-form-item>
            </el-form>
            <el-alert
              type="info"
              :closable="false"
              show-icon
              title="修改成功后当前登录状态保持有效，下次登录请使用新密码。"
            />
          </el-tab-pane>
        </el-tabs>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { userStore } from '../store/user'

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const changing = ref(false)
const tab = ref('info')
const profile = ref({})
const form = reactive({ nickname: '', phone: '' })
const pwdRef = ref()
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== pwd.newPassword) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function load() {
  loading.value = true
  try {
    profile.value = await authApi.profile()
    form.nickname = profile.value.nickname || ''
    form.phone = profile.value.phone || ''
  } catch (e) {
    ElMessage.error(e.message || '资料加载失败')
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  if (!form.nickname || !form.nickname.trim()) {
    ElMessage.warning('昵称不能为空')
    return
  }
  saving.value = true
  try {
    profile.value = await authApi.updateProfile({ nickname: form.nickname.trim(), phone: form.phone.trim() })
    userStore.user = { ...userStore.user, nickname: profile.value.nickname }
    localStorage.setItem('user', JSON.stringify(userStore.user))
    ElMessage.success('资料已更新')
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function resetPwd() {
  pwd.oldPassword = ''
  pwd.newPassword = ''
  pwd.confirm = ''
  pwdRef.value?.clearValidate()
}

async function changePassword() {
  await pwdRef.value.validate()
  changing.value = true
  try {
    await authApi.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码修改成功')
    resetPwd()
  } catch (e) {
    ElMessage.error(e.message || '修改失败')
  } finally {
    changing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.profile-grid {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 22px;
  align-items: start;
  padding: 34px 0 60px;
}
.side-card,
.main-card {
  background: #fff;
  border-radius: 18px;
  border: 1px solid rgba(233, 238, 249, 0.9);
  box-shadow: 0 12px 34px rgba(21, 41, 88, 0.07);
  padding: 26px 22px;
}
.side-card {
  text-align: center;
}
.avatar {
  width: 74px;
  height: 74px;
  margin: 0 auto 14px;
  border-radius: 50%;
  background: linear-gradient(135deg, #5b93ff, #2f6ef2);
  color: #fff;
  font-size: 30px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 10px 24px rgba(47, 110, 242, 0.32);
}
.nick {
  font-size: 18px;
  font-weight: 700;
  color: #1f2534;
}
.uname {
  font-size: 12.5px;
  color: #98a1b3;
  margin: 4px 0 10px;
}
.stats {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 18px;
  margin: 20px 0 14px;
  padding: 14px 0;
  background: #f7faff;
  border-radius: 14px;
}
.stat b {
  display: block;
  font-size: 20px;
  color: #2f6ef2;
}
.stat span {
  font-size: 12px;
  color: #8a93a6;
}
.divider {
  width: 1px;
  height: 30px;
  background: #e7edf9;
}
.meta {
  font-size: 12.5px;
  color: #98a1b3;
  line-height: 2;
}
.side-btn {
  margin-top: 16px;
  width: 100%;
  border-radius: 11px;
}
.main-card {
  padding: 18px 28px 26px;
}
.form {
  max-width: 460px;
  margin-top: 12px;
}
.tip {
  font-size: 12px;
  color: #a2aabc;
  line-height: 1.6;
}
@media (max-width: 860px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}
</style>
