<script setup>
import { computed, ref, watch, onUnmounted } from 'vue'
import { ArrowLeft, Play, Check, Send, LoaderCircle, FileChartColumn } from 'lucide-vue-next'
import { useRoute } from 'vue-router'
import http from '../api/http'
import PageState from '../components/PageState.vue'
import { difficulties, statuses, errorMessage, formatDate } from '../utils/display'
import MoonPhase from '../components/MoonPhase.vue'
const route = useRoute()
const loading = ref(true)
const error = ref('')
const actionError = ref('')
const busy = ref(false)
const interview = ref(null)
const questions = ref([])
const selected = ref(null)
const drafts = ref({})
const submitted = ref({})
const notice = ref('')
let generationTimer
let disposed = false
watch(() => interview.value?.status, (status) => {
  clearTimeout(generationTimer)
  if (status === 'GENERATING') generationTimer = setTimeout(load, 3000)
})
onUnmounted(() => { disposed = true; clearTimeout(generationTimer) })
const current = computed(() => questions.value.find(q => q.id === selected.value))
const allAnswered = computed(() => questions.value.length > 0 && questions.value.every(q => q.status === 'ANSWERED'))
const canStart = computed(() => ['CREATED', 'GENERATION_FAILED'].includes(interview.value?.status))
const startLabel = computed(() => {
  if (busy.value && interview.value?.mode === 'AI') return 'AI 正在生成题目…'
  if (busy.value) return '正在开始…'
  if (interview.value?.status === 'GENERATION_FAILED') return '重新生成并开始'
  return interview.value?.mode === 'AI' ? '生成题目并开始' : '开始面试'
})
async function load() {
  loading.value = true; error.value = ''
  try {
    const [interviewResponse, questionResponse, answerResponse] = await Promise.all([
      http.get(`/interviews/${route.params.id}`),
      http.get(`/interviews/${route.params.id}/questions`),
      http.get(`/interviews/${route.params.id}/answers`),
    ])
    interview.value = interviewResponse.data.data
    questions.value = questionResponse.data.data
    submitted.value = Object.fromEntries(
      answerResponse.data.data.map(answer => [answer.interviewQuestionId, answer.answerContent]),
    )
    if (!questions.value.some(q => q.id === selected.value)) selected.value = (questions.value.find(q => q.status === 'PENDING') || questions.value[0])?.id
  } catch (err) { error.value = errorMessage(err) }
  finally {
    loading.value = false
    clearTimeout(generationTimer)
    if (!disposed && !error.value && interview.value?.status === 'GENERATING') generationTimer = setTimeout(load, 3000)
  }
}
async function startInterview() {
  if (busy.value) return
  busy.value = true; actionError.value = ''
  try { await http.post(`/interviews/${route.params.id}/start`); await load() }
  catch (err) { actionError.value = errorMessage(err); await load() }
  finally { busy.value = false }
}
async function submitAnswer() {
  if (busy.value || !current.value || !drafts.value[selected.value]?.trim()) return
  busy.value = true; actionError.value = ''; notice.value = ''
  const id = selected.value
  const text = drafts.value[id].trim()
  try {
    await http.post(`/interviews/${route.params.id}/questions/${id}/answer`, { answerContent: text })
    submitted.value[id] = text; delete drafts.value[id]
    await load()
    selected.value = (questions.value.find(q => q.status === 'PENDING') || questions.value.find(q => q.id === id))?.id
    notice.value = '答案提交成功。'
  } catch (err) { actionError.value = errorMessage(err) }
  finally { busy.value = false }
}
async function finishInterview() {
  if (busy.value || !allAnswered.value) return
  busy.value = true; actionError.value = ''
  try { interview.value = (await http.post(`/interviews/${route.params.id}/finish`)).data.data; notice.value = '面试已完成。' }
  catch (err) { actionError.value = errorMessage(err) }
  finally { busy.value = false }
}
watch(() => route.params.id, () => { selected.value = null; drafts.value = {}; submitted.value = {}; load() }, { immediate: true })
</script>
<template>
  <section class="workspace">
    <RouterLink to="/interviews" class="back-button"><ArrowLeft :size="17" />返回面试记录</RouterLink>
    <PageState v-if="loading || error" :loading="loading" :error="error" @retry="load" />
    <template v-else-if="interview">
      <div class="page-heading"><div><span class="eyebrow">INTERVIEW #{{ interview.id }}</span><h1>{{ interview.jobType }}</h1><p class="muted">{{ difficulties[interview.difficulty] }} · 创建于 {{ formatDate(interview.createdAt) }}</p></div><span class="status-badge" :class="interview.status.toLowerCase()"><MoonPhase :status="interview.status" />{{ statuses[interview.status] }}</span></div>
      <div class="detail-stats"><div><strong>{{ interview.totalQuestions }}</strong><span>题目总数</span></div><div><strong>{{ interview.answeredQuestions || 0 }}</strong><span>已回答</span></div><div><strong>{{ interview.totalScore ?? '—' }}</strong><span>综合得分</span></div></div>
      <div class="action-bar">
        <button v-if="canStart" class="primary-button" :disabled="busy" @click="startInterview"><LoaderCircle v-if="busy" class="spin" :size="18" /><Play v-else :size="18" />{{ startLabel }}</button>
        <button v-if="interview.status === 'IN_PROGRESS'" class="primary-button" :disabled="busy || !allAnswered" @click="finishInterview"><Check :size="18" />结束面试</button>
        <RouterLink v-if="interview.status === 'FINISHED'" :to="`/interviews/${interview.id}/evaluation`" class="primary-button"><FileChartColumn :size="18" />评估报告</RouterLink>
      </div>
      <p v-if="interview.status === 'GENERATING'" class="notice" role="status">AI 正在生成题目，完成后会自动显示。</p>
      <p v-if="interview.status === 'GENERATION_FAILED' && !actionError" class="notice error" role="alert">AI 题目上次生成失败，可以重新尝试。</p>
      <p v-if="actionError" class="notice error" role="alert">{{ actionError }}</p><p v-if="notice" class="notice success" role="status">{{ notice }}</p>
      <div v-if="questions.length" class="answer-layout">
        <nav class="question-nav" aria-label="面试题目"><button v-for="q in questions" :key="q.id" :disabled="busy" :class="{ active: selected === q.id }" @click="selected = q.id"><span>第 {{ q.questionOrder }} 题</span><Check v-if="q.status === 'ANSWERED'" :size="17" /><span v-else class="muted">待答</span></button></nav>
        <section v-if="current" class="answer-area"><div class="section-heading"><h2>第 {{ current.questionOrder }} 题</h2><span class="status-badge" :class="current.status === 'ANSWERED' ? 'finished' : 'created'">{{ current.status === 'ANSWERED' ? '已提交' : '待回答' }}</span></div><p class="question-text">{{ current.questionContent }}</p>
          <form v-if="interview.status === 'IN_PROGRESS' && current.status === 'PENDING'" @submit.prevent="submitAnswer"><label>你的回答<textarea v-model="drafts[selected]" name="answerContent" rows="12" required :disabled="busy" /></label><div class="answer-footer"><small class="muted">{{ drafts[selected]?.length || 0 }} 字</small><button class="primary-button" :disabled="busy || !drafts[selected]?.trim()"><LoaderCircle v-if="busy" class="spin" :size="18" /><Send v-else :size="18" />提交答案</button></div></form>
          <div v-else class="submitted-answer"><Check :size="20" /><span>答案已提交</span><p v-if="submitted[selected]" class="preserve-text">{{ submitted[selected] }}</p></div>
        </section>
      </div>
    </template>
  </section>
</template>
