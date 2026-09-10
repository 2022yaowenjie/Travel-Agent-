<script setup>
import { computed, ref } from 'vue'
import ItineraryTimeline from './ItineraryTimeline.vue'
import TransportDetails from './TransportDetails.vue'

const props = defineProps({
  plan: { type: Object, required: true }
})

const emit = defineEmits(['adjust'])
const adjustment = ref('')
const adjustError = ref('')

const statusInfo = computed(() => ({
  READY: { label: '方案已生成', tone: 'ready' },
  NEED_MORE_INFO: { label: '需要补充信息', tone: 'waiting' },
  INFEASIBLE: { label: '条件暂不可行', tone: 'danger' }
}[props.plan.status] || { label: props.plan.status, tone: 'waiting' }))

const paceNames = { RELAXED: '轻松', MODERATE: '适中', INTENSIVE: '紧凑' }

function submitAdjustment() {
  adjustError.value = ''
  if (!adjustment.value.trim()) {
    adjustError.value = '请先写下你想调整的内容。'
    return
  }
  emit('adjust', adjustment.value.trim())
  adjustment.value = ''
}
</script>

<template>
  <div class="plan-result">
    <section class="result-overview">
      <div class="overview-main">
        <div class="status-line">
          <span class="status-badge" :class="statusInfo.tone">{{ statusInfo.label }}</span>
          <span>方案 #{{ plan.planId }}</span>
          <span>第 {{ plan.version }} 版</span>
        </div>
        <p class="section-kicker">YOUR TRAVEL BLUEPRINT</p>
        <h2>{{ plan.constraints?.origin }} <i>→</i> {{ plan.constraints?.destination }}</h2>
        <p class="summary">{{ plan.summary || 'Agent 已完成本次处理。' }}</p>
        <div class="constraint-list">
          <span>{{ plan.constraints?.startDate }} 至 {{ plan.constraints?.endDate }}</span>
          <span>{{ plan.constraints?.travelers }} 人</span>
          <span>{{ paceNames[plan.constraints?.pace] || plan.constraints?.pace }}</span>
          <span v-for="interest in plan.constraints?.interests" :key="interest">{{ interest }}</span>
        </div>
      </div>
      <div class="budget-card">
        <small>CORE BUDGET</small>
        <strong><sup>￥</sup>{{ plan.totalEstimatedCost ?? 0 }}</strong>
        <span>往返交通 + 住宿</span>
        <p>设定预算 ￥{{ plan.constraints?.budget }}</p>
      </div>
    </section>

    <div v-if="plan.questions?.length" class="response-message waiting-message">
      <strong>Agent 还需要你补充：</strong>
      <ul><li v-for="question in plan.questions" :key="question">{{ question }}</li></ul>
    </div>
    <div v-if="plan.reasons?.length" class="response-message danger-message">
      <strong>当前条件存在冲突：</strong>
      <ul><li v-for="reason in plan.reasons" :key="reason">{{ reason }}</li></ul>
    </div>

    <TransportDetails :details="plan.transportDetails" />
    <ItineraryTimeline :items="plan.items" />

    <section class="adjust-panel">
      <div>
        <p class="section-kicker">KEEP THE CONVERSATION</p>
        <h2>哪里不合适？继续告诉 Agent。</h2>
        <p>例如：“第二天轻松一点”“酒店换到西湖附近”“重新查询返程车次”。</p>
      </div>
      <form @submit.prevent="submitAdjustment">
        <textarea v-model="adjustment" rows="4" maxlength="2000" placeholder="用自然语言描述你的调整要求……"></textarea>
        <div class="adjust-actions">
          <small v-if="adjustError">{{ adjustError }}</small>
          <span v-else>{{ adjustment.length }} / 2000</span>
          <button class="button-primary" type="submit">提交调整 <b>→</b></button>
        </div>
      </form>
    </section>
  </div>
</template>
