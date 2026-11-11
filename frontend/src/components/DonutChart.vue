<script setup>
import { computed } from 'vue'

const props = defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' },
  items: { type: Array, default: () => [] },
})

// 系列色取自灰白系列令牌 --chart-n1..n6，包一层 color-mix 做半透明填充，
// 让环形图透出面板底色、融进画面（玻璃磨砂感），图例色块与扇区保持一致
const translucent = (v) => `color-mix(in srgb, var(${v}) 70%, transparent)`
const palette = ['--chart-n1', '--chart-n2', '--chart-n3', '--chart-n4', '--chart-n5', '--chart-n6']
const total = computed(() => props.items.reduce((sum, item) => sum + item.value, 0))
const segments = computed(() => {
  let cursor = 0
  return props.items.filter(item => item.value > 0).map((item, index) => {
    const start = cursor
    cursor += item.value / total.value * 100
    return { ...item, color: translucent(palette[index % palette.length]), start, end: cursor }
  })
})
const background = computed(() => total.value
  ? `conic-gradient(${segments.value.map(item => `${item.color} ${item.start}% ${item.end}%`).join(',')})`
  : 'var(--hair)')
const percent = (value) => total.value ? `${Math.round(value / total.value * 100)}%` : '0%'
</script>

<template>
  <article class="trend-panel distribution-panel">
    <header><h2>{{ title }}</h2><p class="muted">{{ subtitle }}</p></header>
    <div v-if="total" class="distribution-content">
      <div class="donut-chart" :style="{ background }" role="img" :aria-label="`${title}，共 ${total} 次`">
        <div><strong>{{ total }}</strong><span>次面试</span></div>
      </div>
      <ul class="chart-legend" aria-label="图例">
        <li v-for="item in segments" :key="item.label">
          <span class="legend-swatch" :style="{ background: item.color }" />
          <span class="legend-label">{{ item.label }}</span>
          <strong>{{ item.value }}</strong>
          <span class="muted">{{ percent(item.value) }}</span>
        </li>
      </ul>
    </div>
    <div v-else class="chart-empty">当前范围内暂无已开始的面试</div>
  </article>
</template>
