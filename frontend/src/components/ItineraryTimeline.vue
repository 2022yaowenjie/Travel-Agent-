<script setup>
import { computed } from 'vue'

const props = defineProps({
  items: { type: Array, default: () => [] }
})

const days = computed(() => {
  const grouped = new Map()
  for (const item of props.items || []) {
    if (!grouped.has(item.dayNumber)) grouped.set(item.dayNumber, [])
    grouped.get(item.dayNumber).push(item)
  }
  return [...grouped.entries()]
    .sort(([a], [b]) => a - b)
    .map(([dayNumber, items]) => ({
      dayNumber,
      items: [...items].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
    }))
})

const categoryNames = {
  OUTBOUND_TRANSPORT: '去程交通',
  RETURN_TRANSPORT: '返程交通',
  ACCOMMODATION: '住宿',
  EXCLUDED: '不计入预算'
}

function shortTime(value) {
  return value ? String(value).slice(0, 5) : '--:--'
}
</script>

<template>
  <section class="itinerary-section">
    <div class="result-heading compact-heading">
      <div>
        <p class="section-kicker">DAILY ITINERARY</p>
        <h2>按天行程</h2>
      </div>
      <span>{{ items.length }} 个安排</span>
    </div>

    <div v-if="!days.length" class="empty-state">
      <strong>暂时没有行程项目</strong>
      <p>请查看 Agent 提出的问题，补充信息后再调整方案。</p>
    </div>

    <div v-for="day in days" :key="day.dayNumber" class="day-block">
      <div class="day-title">
        <span>DAY</span>
        <strong>{{ String(day.dayNumber).padStart(2, '0') }}</strong>
        <i></i>
      </div>
      <div class="timeline">
        <article v-for="item in day.items" :key="item.id || `${item.dayNumber}-${item.sortOrder}`" class="timeline-item">
          <div class="time-column">
            <strong>{{ shortTime(item.startTime) }}</strong>
            <span>{{ shortTime(item.endTime) }}</span>
          </div>
          <div class="timeline-marker"><i></i></div>
          <div class="activity-card">
            <div class="activity-title">
              <h3>{{ item.title }}</h3>
              <span :class="`category-${item.costCategory?.toLowerCase()}`">
                {{ categoryNames[item.costCategory] || item.costCategory }}
              </span>
            </div>
            <p v-if="item.location" class="location">⌖ {{ item.location }}</p>
            <p>{{ item.description }}</p>
            <strong v-if="Number(item.estimatedCost) > 0" class="item-cost">￥{{ item.estimatedCost }}</strong>
          </div>
        </article>
      </div>
    </div>
  </section>
</template>
