<template>
  <article class="card" @click="goDetail">
    <div class="card-media">
      <img v-if="item.imageUrl" :src="item.imageUrl" :alt="item.title" />
      <div v-else class="no-img">
        <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="1.6">
          <rect x="3.5" y="5" width="17" height="14" rx="2.5" />
          <circle cx="9" cy="10" r="1.6" />
          <path d="M4.5 16.5l4.2-3.8 3.4 3 2.6-2.2 4.8 4.2" stroke-linejoin="round" />
        </svg>
        <span>暂无图片</span>
      </div>
      <span class="badge" :class="item.type === 'LOST' ? 'lost' : 'found'">
        {{ item.type === 'LOST' ? '失物' : '招领' }}
      </span>
      <span v-if="item.status === 'RETURNED'" class="returned">已归还</span>
    </div>
    <div class="card-body">
      <h3 class="card-title">{{ item.title }}</h3>
      <p class="card-desc">{{ item.description || '暂无详细描述' }}</p>
      <div class="card-foot">
        <span class="loc">
          <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M12 21s6.5-6.1 6.5-10.5A6.5 6.5 0 0 0 5.5 10.5C5.5 14.9 12 21 12 21Z" stroke-linejoin="round" />
            <circle cx="12" cy="10.3" r="2.2" />
          </svg>
          {{ item.location }}
        </span>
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
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(21, 41, 88, 0.07);
  cursor: pointer;
  transition: transform 0.22s ease, box-shadow 0.22s ease;
  display: flex;
  flex-direction: column;
  border: 1px solid rgba(233, 238, 249, 0.9);
}
.card:hover {
  transform: translateY(-5px);
  box-shadow: 0 20px 40px rgba(21, 41, 88, 0.14);
}
.card-media {
  position: relative;
  height: 176px;
  background: #eef1f7;
  overflow: hidden;
}
.card-media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.5s ease;
}
.card:hover .card-media img {
  transform: scale(1.07);
}
.no-img {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: #a9b3c7;
  font-size: 12.5px;
  background: linear-gradient(135deg, #f1f4fb, #e7ecf7);
}
.badge {
  position: absolute;
  top: 12px;
  left: 12px;
  font-size: 12px;
  font-weight: 600;
  color: #fff;
  padding: 5px 13px;
  border-radius: 999px;
  box-shadow: 0 6px 14px rgba(0, 0, 0, 0.16);
  letter-spacing: 0.4px;
}
.badge.lost {
  background: linear-gradient(135deg, #ff7d95, #ef5f7a);
}
.badge.found {
  background: linear-gradient(135deg, #2fd0c0, #12b3a8);
}
.returned {
  position: absolute;
  top: 12px;
  right: 12px;
  font-size: 11.5px;
  color: #fff;
  background: rgba(27, 35, 52, 0.62);
  padding: 4px 10px;
  border-radius: 999px;
  backdrop-filter: blur(4px);
}
.card-body {
  padding: 15px 16px 0;
  flex: 1;
  display: flex;
  flex-direction: column;
}
.card-title {
  font-size: 16px;
  font-weight: 700;
  line-height: 1.4;
  margin-bottom: 8px;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.card-desc {
  font-size: 13px;
  line-height: 1.7;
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
  border-top: 1px solid #f2f5fb;
  margin-top: 14px;
  padding: 11px 0;
  font-size: 12px;
  color: #98a1b3;
}
.loc {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.time {
  flex: none;
}
</style>
