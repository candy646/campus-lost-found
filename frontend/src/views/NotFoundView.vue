<template>
  <div class="page">
    <div class="container nf">
      <div class="code">404</div>
      <h2>页面走丢了</h2>
      <p>你访问的地址不存在，可能是链接输错了，或者页面已被删除。</p>
      <div class="actions">
        <el-button type="primary" size="large" @click="router.push('/')">回到首页</el-button>
        <el-button size="large" @click="router.back()">返回上一页</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
const router = useRouter()
</script>

<style scoped>
.nf {
  padding: 110px 0 130px;
  text-align: center;
}
.code {
  font-size: 96px;
  font-weight: 800;
  line-height: 1;
  letter-spacing: 4px;
  background: linear-gradient(135deg, #5b93ff, #2f6ef2);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
h2 {
  margin: 14px 0 8px;
  font-size: 22px;
  color: #1f2534;
}
p {
  font-size: 13.5px;
  color: #8a93a6;
}
.actions {
  margin-top: 24px;
  display: flex;
  gap: 12px;
  justify-content: center;
}
</style>
