<script setup>
defineProps({
  details: { type: Object, default: null }
})

function safeLink(value) {
  return typeof value === 'string' && /^https?:\/\//i.test(value)
}

function priceText(option) {
  if (option.displayedPrice) return option.displayedPrice
  if (option.unitPrice != null) return `￥${option.unitPrice}`
  return '价格未返回'
}
</script>

<template>
  <section class="transport-section">
    <div class="result-heading compact-heading">
      <div>
        <p class="section-kicker">RAIL OPTIONS</p>
        <h2>往返交通查询</h2>
      </div>
      <span v-if="details" class="source-badge">{{ details.source }}</span>
    </div>

    <div v-if="!details" class="empty-state">
      <strong>本次方案没有保存交通查询结果</strong>
      <p>可能是 Agent 未调用交通工具，或者这是功能更新前创建的历史方案。</p>
    </div>

    <template v-else>
      <p class="tool-notice">{{ details.notice }}</p>
      <div class="transport-columns">
        <div v-for="leg in [
          { key: 'outboundOptions', label: '去程', route: 'OUTBOUND' },
          { key: 'returnOptions', label: '返程', route: 'RETURN' }
        ]" :key="leg.key" class="transport-leg">
          <div class="leg-heading">
            <span>{{ leg.route }}</span>
            <h3>{{ leg.label }}车次</h3>
            <b>{{ details[leg.key]?.length || 0 }} 个结果</b>
          </div>

          <div v-if="details[leg.key]?.length" class="train-list">
            <article v-for="option in details[leg.key]" :key="`${leg.key}-${option.trainNumber}`" class="train-card">
              <div class="train-topline">
                <strong>{{ option.trainNumber || '车次未返回' }}</strong>
                <span :class="{ masked: option.unitPrice == null }">{{ priceText(option) }}</span>
              </div>
              <div class="train-route">
                <div><b>{{ option.departureTime || '--:--' }}</b><span>{{ option.departureStation }}</span></div>
                <div class="duration-line"><small>{{ option.duration || '耗时未知' }}</small><i></i></div>
                <div><b>{{ option.arrivalTime || '--:--' }}</b><span>{{ option.arrivalStation }}</span></div>
              </div>
              <div class="train-meta">
                <span>{{ option.seatType || '席别未返回' }}</span>
                <span>{{ option.availability || '余票未知' }}</span>
                <span v-if="option.totalPrice != null">{{ option.travelers }} 人合计 ￥{{ option.totalPrice }}</span>
                <span v-else>未计入精确预算</span>
              </div>
              <a v-if="safeLink(option.sourceUrl)" :href="option.sourceUrl" target="_blank" rel="noopener noreferrer">查看服务方详情 ↗</a>
            </article>
          </div>
          <div v-else class="leg-empty">
            <strong>未解析到明确车次</strong>
            <p>美团可能只返回了概括方案，可在下方查看原始结果。</p>
          </div>
        </div>
      </div>

      <details v-if="details.rawContent" class="raw-result">
        <summary>查看美团原始查询结果</summary>
        <pre>{{ details.rawContent }}</pre>
      </details>
    </template>
  </section>
</template>
