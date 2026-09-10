<script setup>
import { nextTick, ref } from 'vue'
import PlanForm from './components/PlanForm.vue'
import PlanResult from './components/PlanResult.vue'
import LoadingPanel from './components/LoadingPanel.vue'
import { adjustTravelPlan, createTravelPlan, getTravelPlan } from './api/travelPlan'

const plan = ref(null)
const loading = ref(false)
const loadingMode = ref('create')
const errorMessage = ref('')
const resultSection = ref(null)

async function run(action, mode) {
  loading.value = true
  loadingMode.value = mode
  errorMessage.value = ''
  try {
    plan.value = await action()
    await nextTick()
    resultSection.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  } catch (error) {
    errorMessage.value = error?.message || '请求失败，请稍后重试。'
  } finally {
    loading.value = false
  }
}

function handleCreate(payload) {
  return run(() => createTravelPlan(payload), 'create')
}

function handleLoad(planId) {
  return run(() => getTravelPlan(planId), 'load')
}

function handleAdjust(message) {
  if (!plan.value?.planId) return
  return run(() => adjustTravelPlan(plan.value.planId, message), 'adjust')
}
</script>

<template>
  <div class="app-shell">
    <header class="site-header">
      <a class="brand" href="#top" aria-label="回到顶部">
        <span class="brand-mark">旅</span>
        <span>
          <strong>旅序</strong>
          <small>TRAVEL AGENT</small>
        </span>
      </a>
      <div class="tech-stack" aria-label="技术栈">
        <span>Spring AI</span>
        <i></i>
        <span>美团旅行</span>
        <i></i>
        <span>高德地图</span>
      </div>
    </header>

    <main id="top">
      <section class="hero">
        <div class="hero-copy">
          <p class="eyebrow">AI TRIP DESIGNER · 2026</p>
          <h1>把复杂的旅行信息，<br /><em>整理成一段好走的路。</em></h1>
          <p class="hero-description">
            描述你的出发地、目的地和偏好。Agent 会查询候选景点、天气、路线、火车票与住宿，
            再按照你的预算生成可以继续调整的行程。
          </p>
          <div class="hero-notes">
            <span><b>01</b> 实时信息不编造</span>
            <span><b>02</b> 预算范围可解释</span>
            <span><b>03</b> 支持自然语言调整</span>
          </div>
        </div>
        <div class="route-art" aria-hidden="true">
          <span class="route-label label-start">出发</span>
          <span class="route-label label-end">抵达</span>
          <div class="route-line"></div>
          <div class="route-dot dot-start"></div>
          <div class="route-dot dot-middle"></div>
          <div class="route-dot dot-end"></div>
          <div class="route-card">
            <small>正在规划</small>
            <strong>天气 · 景点 · 路线</strong>
            <span>一次请求，多工具协作</span>
          </div>
        </div>
      </section>

      <PlanForm :loading="loading" @submit="handleCreate" @load="handleLoad" />

      <div v-if="errorMessage" class="error-banner" role="alert">
        <span class="error-icon">!</span>
        <div>
          <strong>这次请求没有完成</strong>
          <p>{{ errorMessage }}</p>
        </div>
        <button type="button" aria-label="关闭错误提示" @click="errorMessage = ''">×</button>
      </div>

      <LoadingPanel v-if="loading" :mode="loadingMode" />

      <section v-if="plan && !loading" ref="resultSection" class="result-anchor">
        <PlanResult :plan="plan" @adjust="handleAdjust" />
      </section>
    </main>

    <footer>
      <span>旅序 Travel Agent</span>
      <span>课程项目 · 数据以服务方最终页面为准</span>
    </footer>
  </div>
</template>
