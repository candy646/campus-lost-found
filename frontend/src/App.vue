<template>
  <div class="app">
    <NavBar v-if="!isAdminRoute" />
    <router-view />
    <footer v-if="!isAdminRoute" class="footer">
      <div class="container">
        <p>滇池学院 · 校园失物招领平台</p>
        <p class="sub">拾到物品请就近交至宿管室、图书馆前台或保卫处；认领时请携带有效证件核验</p>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import NavBar from './components/NavBar.vue'

const route = useRoute()
/** 管理后台使用独立控制台布局，不显示前台导航与页脚 */
const isAdminRoute = computed(() => route.path.startsWith('/admin'))
</script>

<style scoped>
.app {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}
.footer {
  margin-top: auto;
  padding: 34px 20px;
  border-top: 1px solid #e8ecf4;
  text-align: center;
  color: #98a1b3;
  font-size: 13px;
  line-height: 1.9;
}
.footer .sub {
  font-size: 12.5px;
}
</style>
