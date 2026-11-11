<script setup>
import { computed, onMounted, ref } from 'vue'
import { Award, BarChart3, CalendarRange, Trophy } from 'lucide-vue-next'
import http from '../api/http'
import DonutChart from '../components/DonutChart.vue'
import ScoreLineChart from '../components/ScoreLineChart.vue'
import PageState from '../components/PageState.vue'
import { difficulties, errorMessage } from '../utils/display'

const loading = ref(true)
const error = ref('')
const range = ref('20')
const interviews = ref([])
const startedStatuses = new Set(['IN_PROGRESS', 'FINISHED'])

const started = computed(() => interviews.value
  .filter(item => startedStatuses.has(item.status))
  .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt)))
const scoped = computed(() => range.value === '20' ? started.value.slice(0, 20) : started.value)
const scored = computed(() => scoped.value
  .filter(item => item.status === 'FINISHED' && item.totalScore !== null && item.totalScore !== undefined)
  .sort((a, b) => new Date(a.finishedAt || a.createdAt) - new Date(b.finishedAt || b.createdAt)))
const average = computed(() => scored.value.length
  ? (scored.value.reduce((sum, item) => sum + Number(item.totalScore), 0) / scored.value.length).toFixed(1)
  : '—')
const highest = computed(() => scored.value.length
  ? Math.max(...scored.value.map(item => Number(item.totalScore))).toFixed(1)
  : '—')

function distribution(key, labels = {}) {
  const counts = new Map()
  scoped.value.forEach(item => {
    const label = labels[item[key]] || item[key] || '未设置'
    counts.set(label, (counts.get(label) || 0) + 1)
  })
  return [...counts.entries()].map(([label, value]) => ({ label, value })).sort((a, b) => b.value - a.value)
}

const jobItems = computed(() => distribution('jobType'))
const difficultyItems = computed(() => distribution('difficulty', difficulties))
const scorePoints = computed(() => scored.value.map(item => ({
  id: item.id,
  score: Number(item.totalScore),
  date: item.finishedAt || item.createdAt,
  jobType: item.jobType,
})))

async function load() {
  loading.value = true
  error.value = ''
  try { interviews.value = (await http.get('/interviews')).data.data || [] }
  catch (err) { error.value = errorMessage(err) }
  finally { loading.value = false }
}
onMounted(load)
</script>

<template>
  <section class="workspace trend-workspace">
    <div class="page-moon" aria-hidden="true"></div>
    <div class="page-heading trend-heading">
      <div><span class="eyebrow">PERFORMANCE</span><h1>成绩趋势</h1><p class="muted">回顾模拟面试表现与练习方向分布</p></div>
      <label class="range-control"><CalendarRange :size="18" /><span>时间范围</span><select v-model="range" aria-label="时间范围"><option value="all">全部</option><option value="20">近20次</option></select></label>
    </div>
    <PageState v-if="loading || error" :loading="loading" :error="error" @retry="load" />
    <template v-else>
      <div class="trend-summary" aria-label="成绩概览">
        <div><span class="summary-icon green"><BarChart3 :size="21" /></span><p><span>总面试次数</span><strong>{{ scoped.length }}</strong></p></div>
        <div><span class="summary-icon blue"><Award :size="21" /></span><p><span>平均成绩</span><strong>{{ average }}<small v-if="average !== '—'"> 分</small></strong></p></div>
        <div><span class="summary-icon amber"><Trophy :size="21" /></span><p><span>最高得分</span><strong>{{ highest }}<small v-if="highest !== '—'"> 分</small></strong></p></div>
      </div>
      <div class="distribution-grid">
        <DonutChart title="岗位选择占比" :subtitle="`${range === '20' ? '近20次' : '全部'}已开始面试`" :items="jobItems" />
        <DonutChart title="难度选择占比" :subtitle="`${range === '20' ? '近20次' : '全部'}已开始面试`" :items="difficultyItems" />
      </div>
      <ScoreLineChart :points="scorePoints" />
    </template>
  </section>
</template>
