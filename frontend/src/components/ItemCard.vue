<template>
  <article class="card" @click="goDetail">
    <div class="card-media">
      <img v-if="item.imageUrl" :src="item.imageUrl" :alt="item.title" />
      <div v-else class="no-img">暂无图片</div>
      <span class="badge" :class="item.type === 'LOST' ? 'lost' : 'found'">
        {{ item.type === 'LOST' ? '失物' : '招领' }}
      </span>
      <span v-if="item.status === 'RETURNED'" class="returned">已归还</span>
    </div>
    <div class="card-body">
      <h3 class="card-title">{{ item.title }}</h3>
      <p class="card-desc">{{ item.description || '暂无详细描述' }}</p>
      <div class="card-foot">
        <span class="loc">📍 {{ item.location }}</span>
        <span class="time">{{ formatTime(item.createdAt) }}</span>
      </div>
    </div>
  </article>
</template>

<script setup>
import { useRouter } from 'vue-router'

const props = defineProps({
  item: { type: Object, required: true }
})

const router = useRouter()

function goDetail() {
  router.push(`/item/${props.item.id}`)
}

function formatTime(value) {
  if (!value) return ''
  return value.replace('T', ' ').slice(5, 16)
}
</script>

<style scoped>
.card {
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 6px 20px rgba(28, 45, 90, 0.07);
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
  display: flex;
  flex-direction: column;
}
.card:hover {
  transform: translateY(-4px);
  box-shadow: 0 14px 30px rgba(28, 45, 90, 0.13);
}
.card-media {
  position: relative;
  height: 168px;
  background: #eef1f7;
  overflow: hidden;
}
.card-media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.45s ease;
}
.card:hover .card-media img {
  transform: scale(1.06);
}
.no-img {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #aab2c3;
  font-size: 14px;
  background: linear-gradient(135deg, #f0f3fa, #e6ebf6);
}
.badge {
  position: absolute;
  top: 12px;
  left: 12px;
  font-size: 12px;
  font-weight: 600;
  color: #fff;
  padding: 5px 14px;
  border-radius: 999px;
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.14);
}
.badge.lost {
  background: var(--pink);
}
.badge.found {
  background: var(--teal);
}
.returned {
  position: absolute;
  top: 12px;
  right: 12px;
  font-size: 12px;
  color: #fff;
  background: rgba(31, 37, 52, 0.6);
  padding: 4px 10px;
  border-radius: 999px;
}
.card-body {
  padding: 16px 16px 0;
  flex: 1;
  display: flex;
  flex-direction: column;
}
.card-title {
  font-size: 17px;
  font-weight: 700;
  line-height: 1.35;
  margin-bottom: 8px;
}
.card-desc {
  font-size: 13.5px;
  line-height: 1.65;
  color: var(--gray);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 44px;
}
.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  border-top: 1px dashed var(--line);
  margin-top: 14px;
  padding: 12px 0;
  font-size: 12.5px;
  color: #98a1b3;
}
.loc {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.time {
  flex: none;
}
</style>
