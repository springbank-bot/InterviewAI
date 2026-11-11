<script setup>
import { computed, ref, watch } from 'vue'
import { ArrowLeft, Sparkles, Download, LoaderCircle } from 'lucide-vue-next'
import { useRoute } from 'vue-router'
import http from '../api/http'
import PageState from '../components/PageState.vue'
import { errorMessage, formatDate } from '../utils/display'
const route = useRoute()
const loading = ref(true)
const busy = ref(false)
const error = ref('')
const actionError = ref('')
const interview = ref(null)
const report = ref(null)
const dimensions = { professionalScore: '专业能力', communicationScore: '沟通能力', logicScore: '逻辑能力', expressionScore: '表达能力', knowledgeScore: '知识掌握' }
const canGenerate = computed(() => interview.value?.status === 'FINISHED')
async function load() {
  loading.value = true; error.value = ''; report.value = null
  try {
    interview.value = (await http.get(`/interviews/${route.params.id}`)).data.data
    if (canGenerate.value) {
      try { report.value = (await http.get(`/interviews/${route.params.id}/evaluation`)).data.data }
      catch (err) { if (err.response?.status !== 404) throw err }
    }
  } catch (err) { error.value = errorMessage(err) }
  finally { loading.value = false }
}
async function generate() {
  if (busy.value || !canGenerate.value) return
  busy.value = true; actionError.value = ''
  try { report.value = (await http.post(`/interviews/${route.params.id}/evaluation`)).data.data }
  catch (err) { actionError.value = errorMessage(err) }
  finally { busy.value = false }
}
function download() {
  const value = report.value
  const text = [interview.value.jobType, `综合得分：${value.overallScore}`, ...Object.entries(dimensions).map(([key, label]) => `${label}：${value[key]}`), ...Object.entries({ summary: '综合评价', strengths: '优势', weaknesses: '不足', suggestions: '改进建议' }).map(([key, label]) => `\n${label}\n${value[key]}`)].join('\n')
  const url = URL.createObjectURL(new Blob([text], { type: 'text/plain;charset=utf-8' }))
  const link = document.createElement('a'); link.href = url; link.download = `InterviewAI-${route.params.id}.txt`; link.click(); URL.revokeObjectURL(url)
}
watch(() => route.params.id, load, { immediate: true })
</script>
<template>
  <section class="workspace"><RouterLink :to="`/interviews/${route.params.id}`" class="back-button"><ArrowLeft :size="17" />返回面试详情</RouterLink>
    <PageState v-if="loading || error" :loading="loading" :error="error" @retry="load" />
    <template v-else><div class="page-heading"><div><span class="eyebrow">EVALUATION</span><h1>评估报告</h1><p class="muted">{{ interview?.jobType }} · 面试 #{{ route.params.id }}</p></div><button v-if="report" class="secondary-button" @click="download"><Download :size="18" />下载报告</button></div>
      <PageState v-if="!report" :title="canGenerate ? '尚未生成评估报告' : '请先完成面试'"><button v-if="canGenerate" class="primary-button" :disabled="busy" @click="generate"><LoaderCircle v-if="busy" :size="18" class="spin" /><Sparkles v-else :size="18" />{{ busy ? '正在生成评估…' : '生成 AI 评估' }}</button></PageState>
      <p v-if="actionError" class="notice error" role="alert">{{ actionError }}</p>
      <template v-if="report"><div class="report-overview"><div class="overall-score"><strong>{{ report.overallScore }}</strong><span>/ 100 综合得分</span></div><div class="score-bars"><div v-for="(label, key) in dimensions" :key="key"><div><span>{{ label }}</span><strong>{{ report[key] }}</strong></div><progress :value="report[key]" max="100" /></div></div></div>
        <section v-for="(label, key) in { summary: '综合评价', strengths: '表现优势', weaknesses: '待提升项', suggestions: '改进建议' }" :key="key" class="report-section"><h2>{{ label }}</h2><p class="preserve-text">{{ report[key] }}</p></section>
        <p class="muted report-meta">{{ report.aiModel }} · {{ formatDate(report.createdAt) }}</p>
      </template>
    </template>
  </section>
</template>
