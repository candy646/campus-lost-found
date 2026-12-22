<template>
  <div class="auth-page">
    <div class="auth-shell">
      <aside class="auth-brand">
        <div class="brand-top">
          <span class="logo-mark">寻</span>
          <b>校园失物招领</b>
        </div>
        <h2>加入我们<br />一起帮物品回家</h2>
        <ul class="brand-points">
          <li>拾到物品可以发布招领，失主会找到你</li>
          <li>丢失物品发布失物求助，全校同学帮你留意</li>
          <li>认领需通过凭证核验，避免冒领</li>
        </ul>
        <div class="brand-foot">滇池学院 · 校园失物招领平台</div>
      </aside>

      <div class="auth-card">
        <div class="auth-head">
          <h2>注册新账号</h2>
          <p>注册成功后自动登录，可立即发布信息</p>
        </div>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <div class="row">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="form.username" placeholder="3-20 位字母或数字" size="large" />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="form.nickname" placeholder="如：张同学" size="large" />
            </el-form-item>
          </div>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="选填，方便失主联系" size="large" />
          </el-form-item>
          <div class="row">
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" type="password" placeholder="6-32 位密码" size="large" show-password />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirm">
              <el-input v-model="form.confirm" type="password" placeholder="请再次输入密码" size="large" show-password />
            </el-form-item>
          </div>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">注 册</el-button>
        </el-form>
        <div class="auth-foot">
          已有账号？<router-link to="/login" class="link">返回登录</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { setLogin } from '../store/user'

const router = useRouter()
const formRef = ref()
const loading = ref(false)

const form = reactive({ username: '', nickname: '', phone: '', password: '', confirm: '' })

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度需为 3-20 位', trigger: 'blur' }
  ],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  phone: [
    {
      required: false,
      validator: (rule, value, callback) => {
        if (!value) return callback()
        if (!/^(1[3-9]\d{9}|0\d{2,3}-?\d{7,8})$/.test(value)) callback(new Error('请输入 11 位手机号或带区号座机号'))
        else callback()
      },
      trigger: 'blur'
    }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function submit() {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const auth = await authApi.register({
        username: form.username,
        password: form.password,
        nickname: form.nickname,
        phone: form.phone
      })
      setLogin(auth)
      ElMessage.success('注册成功，已自动登录')
      router.replace('/')
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.auth-page {
  min-height: calc(100vh - 68px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 44px 20px;
  background: radial-gradient(900px 400px at 15% 0%, #e8f0ff 0%, rgba(232, 240, 255, 0) 60%),
    radial-gradient(700px 380px at 90% 100%, #e6faf7 0%, rgba(230, 250, 247, 0) 65%), #f5f7fc;
}
.auth-shell {
  width: 100%;
  max-width: 940px;
  display: grid;
  grid-template-columns: 0.95fr 1.05fr;
  background: #fff;
  border-radius: 22px;
  overflow: hidden;
  box-shadow: 0 26px 60px rgba(21, 41, 88, 0.14);
}
.auth-brand {
  position: relative;
  padding: 40px 34px;
  color: #fff;
  background: linear-gradient(150deg, #3f7bf6 0%, #2f6ef2 45%, #1d4fc4 100%);
  display: flex;
  flex-direction: column;
}
.auth-brand::after {
  content: '';
  position: absolute;
  width: 320px;
  height: 320px;
  right: -140px;
  bottom: -150px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(64, 220, 208, 0.45), rgba(64, 220, 208, 0));
}
.brand-top {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 15px;
  font-weight: 600;
  position: relative;
}
.logo-mark {
  width: 36px;
  height: 36px;
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  color: #fff;
  font-size: 17px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}
.auth-brand h2 {
  margin-top: 34px;
  font-size: 24px;
  line-height: 1.45;
  font-weight: 800;
  position: relative;
}
.brand-points {
  margin-top: 22px;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 13px;
  font-size: 13px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.88);
  position: relative;
}
.brand-points li {
  position: relative;
  padding-left: 20px;
}
.brand-points li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #7ff0e3;
  box-shadow: 0 0 0 4px rgba(127, 240, 227, 0.18);
}
.brand-foot {
  margin-top: auto;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.62);
  position: relative;
}
.auth-card {
  padding: 38px 38px 30px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.auth-head {
  margin-bottom: 16px;
}
.auth-head h2 {
  font-size: 22px;
  margin-bottom: 8px;
}
.auth-head p {
  font-size: 13px;
  color: var(--gray);
}
.row {
  display: flex;
  gap: 14px;
}
.row > * {
  flex: 1;
  min-width: 0;
}
.submit {
  width: 100%;
  margin-top: 6px;
  border-radius: 12px;
  height: 46px;
  font-size: 15px;
  font-weight: 600;
}
.auth-foot {
  margin-top: 16px;
  text-align: center;
  font-size: 13.5px;
  color: var(--gray);
}
.link {
  color: var(--primary);
  font-weight: 600;
}
@media (max-width: 820px) {
  .auth-shell {
    grid-template-columns: 1fr;
    max-width: 460px;
  }
  .auth-brand {
    padding: 24px 24px 22px;
  }
  .auth-brand h2 {
    margin-top: 16px;
    font-size: 20px;
  }
  .brand-points,
  .brand-foot {
    display: none;
  }
  .auth-card {
    padding: 26px 22px 24px;
  }
  .row {
    flex-direction: column;
    gap: 0;
  }
}
</style>
