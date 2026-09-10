<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({
  mode: { type: String, default: 'create' }
})

const elapsed = ref(0)
let timer

const messages = [
  '正在整理你的旅行约束',
  '正在连接美团旅行数据',
  '正在核验天气与地点路线',
  '正在组合每天的时间安排',
  '正在检查核心预算与行程可行性'
]

const title = computed(() => ({
  create: 'Agent 正在设计你的行程',
  adjust: 'Agent 正在重新调整方案',
  load: '正在读取已保存的方案'
}[props.mode] || '正在处理请求'))

const currentMessage = computed(() => messages[Math.min(Math.floor(elapsed.value / 18), messages.length - 1)])
const elapsedText = computed(() => {
  const minutes = Math.floor(elapsed.value / 60)
  const seconds = String(elapsed.value % 60).padStart(2, '0')
  return minutes ? `${minutes}:${seconds}` : `${elapsed.value} 秒`
})

onMounted(() => {
  timer = window.setInterval(() => elapsed.value++, 1000)
})

onBeforeUnmount(() => window.clearInterval(timer))
</script>

<template>
  <section class="loading-panel" aria-live="polite">
    <div class="loading-orbit">
      <span></span><span></span><span></span>
      <b>AI</b>
    </div>
    <div>
      <p class="section-kicker">AGENT WORKING</p>
      <h2>{{ title }}</h2>
      <p>{{ currentMessage }}，请不要关闭页面。</p>
      <small>已等待 {{ elapsedText }} · 首次调用美团服务可能需要数分钟</small>
      <div class="loading-track"><i></i></div>
    </div>
  </section>
</template>
