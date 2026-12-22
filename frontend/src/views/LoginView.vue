<template>
  <div class="auth-page">
    <div class="auth-shell">
      <aside class="auth-brand">
        <div class="brand-top">
          <span class="logo-mark">寻</span>
          <b>校园失物招领</b>
        </div>
        <h2>让每一件物品<br />都能回到主人身边</h2>
        <ul class="brand-points">
          <li>发布失物 / 招领信息，审核通过后全校可见</li>
          <li>在线认领 + 凭证核验，整条流程可追踪</li>
          <li>站内通知实时提醒审核与认领结果</li>
        </ul>
        <div class="brand-foot">滇池学院 · 校园失物招领平台</div>
      </aside>

      <div class="auth-card">
        <div class="auth-head">
          <h2>欢迎回来</h2>
          <p>登录后即可发布信息、留言联系与提交认领</p>
        </div>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" size="large" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large" show-password @keyup.enter="submit" />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">登 录</el-button>
        </el-form>
        <div class="auth-foot">
          还没有账号？<router-link to="/register" class="link">立即注册</router-link>
        </div>
        <div class="tip">测试账号：admin / admin123（管理员）<br />zhangsan / 123456（学生）</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { setLogin } from '../store/user'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const loading = ref(false)

const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const auth = await authApi.login(form)
      setLogin(auth)
      ElMessage.success(auth.user.role === 'ADMIN' ? '登录成功，已进入管理后台' : '登录成功')
      router.replace(route.query.redirect || (auth.user.role === 'ADMIN' ? '/admin' : '/'))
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
  max-width: 900px;
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  background: #fff;
  border-radius: 22px;
  overflow: hidden;
  box-shadow: 0 26px 60px rgba(21, 41, 88, 0.14);
}
.auth-brand {
  position: relative;
  padding: 40px 38px;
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
  margin-top: 40px;
  font-size: 26px;
  line-height: 1.45;
  font-weight: 800;
  letter-spacing: 0.4px;
  position: relative;
}
.brand-points {
  margin-top: 26px;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 14px;
  font-size: 13.5px;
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
  padding: 44px 40px 34px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.auth-head {
  margin-bottom: 20px;
}
.auth-head h2 {
  font-size: 23px;
  margin-bottom: 8px;
}
.auth-head p {
  font-size: 13px;
  color: var(--gray);
  line-height: 1.7;
}
.submit {
  width: 100%;
  margin-top: 8px;
  border-radius: 12px;
  height: 46px;
  font-size: 15px;
  font-weight: 600;
}
.auth-foot {
  margin-top: 18px;
  text-align: center;
  font-size: 13.5px;
  color: var(--gray);
}
.link {
  color: var(--primary);
  font-weight: 600;
}
.tip {
  margin-top: 16px;
  padding: 11px 12px;
  background: #f6f8fd;
  border-radius: 10px;
  font-size: 12px;
  color: #7c8598;
  text-align: center;
  line-height: 1.8;
}
@media (max-width: 800px) {
  .auth-shell {
    grid-template-columns: 1fr;
    max-width: 440px;
  }
  .auth-brand {
    padding: 26px 26px 24px;
  }
  .auth-brand h2 {
    margin-top: 18px;
    font-size: 21px;
  }
  .brand-points,
  .brand-foot {
    display: none;
  }
  .auth-card {
    padding: 28px 24px 26px;
  }
}
</style>
