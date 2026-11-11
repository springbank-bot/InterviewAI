<script setup>
import { computed } from 'vue'
import { formatDate } from '../utils/display'

const props = defineProps({ points: { type: Array, default: () => [] } })
const width = 920
const height = 300
const padding = { top: 24, right: 24, bottom: 54, left: 48 }
const plotWidth = width - padding.left - padding.right
const plotHeight = height - padding.top - padding.bottom
const ticks = [0, 20, 40, 60, 80, 100]
const x = (index) => props.points.length <= 1
  ? padding.left + plotWidth / 2
  : padding.left + index * plotWidth / (props.points.length - 1)
const y = (score) => padding.top + (100 - score) / 100 * plotHeight
const path = computed(() => props.points.map((point, index) =>
  `${index ? 'L' : 'M'} ${x(index).toFixed(1)} ${y(point.score).toFixed(1)}`).join(' '))
const areaPath = computed(() => !props.points.length ? ''
  : `${path.value} L ${x(props.points.length - 1)} ${padding.top + plotHeight} L ${x(0)} ${padding.top + plotHeight} Z`)
const labelIndexes = computed(() => {
  if (props.points.length <= 6) return props.points.map((_, index) => index)
  const result = new Set([0, props.points.length - 1])
  const step = (props.points.length - 1) / 5
  for (let i = 1; i < 5; i += 1) result.add(Math.round(i * step))
  return [...result].sort((a, b) => a - b)
})
const shortDate = (value) => new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit' }).format(new Date(value))
</script>

<template>
  <article class="trend-panel score-panel">
    <header><h2>成绩变化趋势</h2><p class="muted">按完成时间排列，仅展示已生成综合得分的面试</p></header>
    <div v-if="points.length" class="line-chart-wrap">
      <svg class="line-chart" :viewBox="`0 0 ${width} ${height}`" role="img" aria-label="模拟面试成绩折线图">
        <defs>
          <linearGradient id="score-area" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" class="area-start" stop-opacity=".24" />
            <stop offset="100%" class="area-end" stop-opacity=".02" />
          </linearGradient>
          <linearGradient id="score-stroke" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" class="stroke-soft" />
            <stop offset="100%" class="stroke-deep" />
          </linearGradient>
        </defs>
        <g v-for="tick in ticks" :key="tick">
          <line :x1="padding.left" :x2="width - padding.right" :y1="y(tick)" :y2="y(tick)" class="chart-grid-line" />
          <text :x="padding.left - 12" :y="y(tick) + 4" text-anchor="end" class="chart-axis-label">{{ tick }}</text>
        </g>
        <path :d="areaPath" fill="url(#score-area)" />
        <path :d="path" class="score-line" stroke="url(#score-stroke)" />
        <g v-for="(point, index) in points" :key="point.id">
          <circle :cx="x(index)" :cy="y(point.score)" r="5" class="score-point">
            <title>{{ formatDate(point.date) }} · {{ point.jobType }} · {{ point.score }} 分</title>
          </circle>
          <text v-if="labelIndexes.includes(index)" :x="x(index)" :y="height - 24" text-anchor="middle" class="chart-axis-label">{{ shortDate(point.date) }}</text>
        </g>
      </svg>
    </div>
    <div v-else class="chart-empty">当前范围内暂无已评分的面试</div>
  </article>
</template>
