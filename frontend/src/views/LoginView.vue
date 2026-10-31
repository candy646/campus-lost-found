<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-head">
        <span class="logo-mark">寻</span>
        <h2>欢迎回来</h2>
        <p>登录后即可发布失物 / 招领信息</p>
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
      <div class="tip">测试账号：admin / admin123（管理员）&nbsp;|&nbsp; zhangsan / 123456（学生）</div>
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
      ElMessage.success('登录成功')
      router.replace(route.query.redirect || '/')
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
  min-height: calc(100vh - 66px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  background: linear-gradient(135deg, #eef3ff, #eafaf8);
}
.auth-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border-radius: 16px;
  padding: 34px 32px 26px;
  box-shadow: 0 18px 46px rgba(28, 45, 90, 0.12);
}
.auth-head {
  text-align: center;
  margin-bottom: 22px;
}
.logo-mark {
  width: 44px;
  height: 44px;
  margin: 0 auto 12px;
  border-radius: 12px;
  background: linear-gradient(135deg, #3f7bf6, #22b8b0);
  color: #fff;
  font-size: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.auth-head h2 {
  font-size: 22px;
  margin-bottom: 6px;
}
.auth-head p {
  font-size: 13.5px;
  color: var(--gray);
}
.submit {
  width: 100%;
  margin-top: 6px;
  border-radius: 9px;
}
.auth-foot {
  margin-top: 18px;
  text-align: center;
  font-size: 14px;
  color: var(--gray);
}
.link {
  color: var(--primary);
  font-weight: 500;
}
.tip {
  margin-top: 16px;
  padding: 10px 12px;
  background: #f6f8fd;
  border-radius: 8px;
  font-size: 12px;
  color: #7c8598;
  text-align: center;
  line-height: 1.7;
}
</style>
