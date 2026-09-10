<script setup>
import { computed, reactive, ref } from 'vue'

defineProps({
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['submit', 'load'])

const interests = ['自然风景', '历史文化', '城市漫步', '当地美食', '摄影', '博物馆', '亲子', '购物']
const loadPlanId = ref('')
const formError = ref('')

function dateAfter(days) {
  const date = new Date()
  date.setDate(date.getDate() + days)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const form = reactive({
  sessionId: `web-${Date.now().toString(36)}`,
  origin: '上海',
  destination: '杭州',
  startDate: dateAfter(1),
  endDate: dateAfter(2),
  budget: 3000,
  travelers: 1,
  interests: ['自然风景', '历史文化'],
  pace: 'MODERATE',
  restrictionsText: '优先乘坐高铁\n酒店靠近地铁站',
  message: '请使用美团旅行查询推荐景点、往返火车票和酒店，使用高德查询天气并规划景点之间的路线。不要编造实时信息，核心预算只计算往返交通和住宿。'
})

const tripDays = computed(() => {
  if (!form.startDate || !form.endDate) return 0
  const start = new Date(`${form.startDate}T00:00:00`)
  const end = new Date(`${form.endDate}T00:00:00`)
  return Math.floor((end - start) / 86_400_000) + 1
})

function toggleInterest(value) {
  const index = form.interests.indexOf(value)
  if (index >= 0) form.interests.splice(index, 1)
  else form.interests.push(value)
}

function swapCities() {
  const origin = form.origin
  form.origin = form.destination
  form.destination = origin
}

function submit() {
  formError.value = ''
  if (!form.origin.trim() || !form.destination.trim()) {
    formError.value = '请填写出发地和目的地。'
    return
  }
  if (tripDays.value < 1) {
    formError.value = '结束日期不能早于开始日期。'
    return
  }
  if (!form.message.trim()) {
    formError.value = '请填写给旅行 Agent 的说明。'
    return
  }
  const restrictions = form.restrictionsText
    .split(/[\n,，；;]/)
    .map(value => value.trim())
    .filter(Boolean)

  emit('submit', {
    sessionId: form.sessionId,
    message: form.message.trim(),
    origin: form.origin.trim(),
    destination: form.destination.trim(),
    startDate: form.startDate,
    endDate: form.endDate,
    budget: Number(form.budget),
    travelers: Number(form.travelers),
    interests: [...form.interests],
    pace: form.pace,
    restrictions
  })
}

function loadExisting() {
  const planId = Number(loadPlanId.value)
  if (!Number.isInteger(planId) || planId < 1) {
    formError.value = '请输入有效的方案 ID。'
    return
  }
  formError.value = ''
  emit('load', planId)
}
</script>

<template>
  <section class="planner-panel" aria-labelledby="planner-title">
    <div class="panel-heading">
      <div>
        <p class="section-kicker">CREATE A JOURNEY</p>
        <h2 id="planner-title">告诉我，这次想去哪里？</h2>
      </div>
      <div class="load-existing">
        <label for="plan-id">已有方案</label>
        <input id="plan-id" v-model="loadPlanId" type="number" min="1" placeholder="输入 ID" :disabled="loading" />
        <button type="button" class="button-quiet" :disabled="loading" @click="loadExisting">打开</button>
      </div>
    </div>

    <form @submit.prevent="submit">
      <div class="city-row">
        <label class="field city-field">
          <span>从哪里出发</span>
          <input v-model="form.origin" maxlength="100" required :disabled="loading" />
        </label>
        <button type="button" class="swap-button" aria-label="交换出发地和目的地" :disabled="loading" @click="swapCities">⇄</button>
        <label class="field city-field">
          <span>想去哪里</span>
          <input v-model="form.destination" maxlength="100" required :disabled="loading" />
        </label>
      </div>

      <div class="form-grid four-columns">
        <label class="field">
          <span>出发日期</span>
          <input v-model="form.startDate" type="date" required :disabled="loading" />
        </label>
        <label class="field">
          <span>结束日期 <small v-if="tripDays > 0">共 {{ tripDays }} 天</small></span>
          <input v-model="form.endDate" type="date" required :disabled="loading" />
        </label>
        <label class="field">
          <span>核心预算 / 元</span>
          <input v-model.number="form.budget" type="number" min="1" step="100" required :disabled="loading" />
        </label>
        <label class="field">
          <span>出行人数</span>
          <input v-model.number="form.travelers" type="number" min="1" max="20" required :disabled="loading" />
        </label>
      </div>

      <div class="form-grid two-columns">
        <fieldset class="field-group">
          <legend>旅行节奏</legend>
          <div class="segmented-control">
            <label><input v-model="form.pace" type="radio" value="RELAXED" /><span>轻松</span></label>
            <label><input v-model="form.pace" type="radio" value="MODERATE" /><span>适中</span></label>
            <label><input v-model="form.pace" type="radio" value="INTENSIVE" /><span>紧凑</span></label>
          </div>
        </fieldset>

        <label class="field">
          <span>其他限制 <small>每行一条</small></span>
          <textarea v-model="form.restrictionsText" rows="3" maxlength="1000" :disabled="loading"></textarea>
        </label>
      </div>

      <fieldset class="field-group interest-group">
        <legend>旅行兴趣</legend>
        <div class="interest-list">
          <button
            v-for="interest in interests"
            :key="interest"
            type="button"
            class="interest-chip"
            :class="{ selected: form.interests.includes(interest) }"
            :aria-pressed="form.interests.includes(interest)"
            :disabled="loading"
            @click="toggleInterest(interest)"
          >
            {{ interest }}
          </button>
        </div>
      </fieldset>

      <label class="field prompt-field">
        <span>告诉 Agent 你更具体的要求</span>
        <textarea v-model="form.message" rows="4" maxlength="2000" required :disabled="loading"></textarea>
        <small>{{ form.message.length }} / 2000</small>
      </label>

      <input v-model="form.sessionId" type="hidden" />

      <div v-if="formError" class="form-error">{{ formError }}</div>
      <div class="submit-row">
        <p>预算仅统计往返交通和住宿，其他费用会标记为未计入。</p>
        <button class="button-primary" type="submit" :disabled="loading">
          <span>{{ loading ? '正在规划' : '开始生成旅行方案' }}</span>
          <b>→</b>
        </button>
      </div>
    </form>
  </section>
</template>
