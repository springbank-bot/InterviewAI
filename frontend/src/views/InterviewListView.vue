<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ArrowUpRight, Plus, Search, LoaderCircle, Library, Sparkles } from 'lucide-vue-next'
import { useRouter } from 'vue-router'
import http from '../api/http'
import AppDialog from '../components/AppDialog.vue'
import PageState from '../components/PageState.vue'
import { difficulties, difficultyStars, statuses, formatDate, errorMessage } from '../utils/display'
import MoonPhase from '../components/MoonPhase.vue'
const router = useRouter()
const interviews = ref([])
const search = ref('')
const status = ref('')
const loading = ref(true)
const error = ref('')
const notice = ref('')
const showCreate = ref(false)
const loadingOptions = ref(false)
const saving = ref(false)
const formError = ref('')
const resumes = ref([])
const questions = ref([])
const form = ref({ resumeId: '', jobType: '', difficulty: 'MEDIUM', mode: 'QUESTION_BANK', totalQuestions: 1 })
const jobs = computed(() => [...new Set(questions.value.map(q => q.jobType))].filter(Boolean))
const isAiMode = computed(() => form.value.mode === 'AI')
const availableCount = computed(() => questions.value.filter(q => q.jobType === form.value.jobType && q.difficulty === form.value.difficulty).length)
const filtered = computed(() => interviews.value.filter(i => (!status.value || i.status === status.value) && `${i.id} ${i.jobType} ${statuses[i.status]} ${difficulties[i.difficulty]}`.toLowerCase().includes(search.value.trim().toLowerCase())))
const progressPercent = (item) => {
  const total = item.totalQuestions || 1
  const percent = Math.min(100, Math.round((item.answeredQuestions || 0) / total * 100))
  return `${Math.max(percent, 2)}%`
}
watch(availableCount, (count) => {
  if (!isAiMode.value) form.value.totalQuestions = Math.max(1, Math.min(form.value.totalQuestions, count, 20))
})
watch(isAiMode, (enabled) => {
  form.value.totalQuestions = Math.min(form.value.totalQuestions, enabled ? 5 : 20)
  if (!enabled && !jobs.value.includes(form.value.jobType)) form.value.jobType = jobs.value[0] || ''
})
async function load() {
  loading.value = true; error.value = ''
  try { interviews.value = (await http.get('/interviews')).data.data }
  catch (err) { error.value = errorMessage(err) }
  finally { loading.value = false }
}
async function openCreate() {
  showCreate.value = true; loadingOptions.value = true; formError.value = ''
  try {
    const [resumeResult, questionResult] = await Promise.allSettled([http.get('/resumes'), http.get('/questions')])
    if (resumeResult.status === 'rejected') throw resumeResult.reason
    resumes.value = resumeResult.value.data.data
    questions.value = questionResult.status === 'fulfilled' ? questionResult.value.data.data : []
    const mode = jobs.value.length ? 'QUESTION_BANK' : 'AI'
    form.value = { resumeId: resumes.value[0]?.id || '', jobType: jobs.value[0] || '', difficulty: 'MEDIUM', mode, totalQuestions: 1 }
    if (questionResult.status === 'rejected') formError.value = '题库选项加载失败，仍可使用 AI 出题。'
  } catch (err) { formError.value = errorMessage(err) }
  finally { loadingOptions.value = false }
}
async function createInterview() {
  if (saving.value || loadingOptions.value) return
  formError.value = ''
  if (isAiMode.value && !form.value.jobType.trim()) { formError.value = '请填写目标岗位。'; return }
  if (!isAiMode.value && (!availableCount.value || form.value.totalQuestions > availableCount.value)) { formError.value = '当前岗位和难度的可用题目不足。'; return }
  saving.value = true
  try {
    const payload = { ...form.value, jobType: form.value.jobType.trim(), resumeId: form.value.resumeId ? Number(form.value.resumeId) : null }
    const { data } = await http.post('/interviews', payload)
    showCreate.value = false
    await router.push(`/interviews/${data.data.id}`)
  } catch (err) { formError.value = errorMessage(err) }
  finally { saving.value = false }
}
onMounted(load)
</script>
<template>
  <section class="workspace">
    <div class="page-moon" aria-hidden="true"></div>
    <div class="page-heading"><div><span class="eyebrow">WORKSPACE</span><h1>面试记录</h1><p class="muted">共 {{ interviews.length }} 次练习 · {{ interviews.filter(i => i.status === 'FINISHED').length }} 次已完成</p></div><button class="primary-button gold-button" @click="openCreate"><Plus :size="18" />新建面试</button></div>
    <div class="toolbar"><label class="search-box"><Search :size="18" /><input v-model="search" aria-label="搜索面试" placeholder="搜索岗位、状态或编号" /></label><select v-model="status" aria-label="面试状态"><option value="">全部状态</option><option v-for="(label, key) in statuses" :key="key" :value="key">{{ label }}</option></select><button class="secondary-button" @click="load" :disabled="loading">刷新</button></div>
    <p v-if="notice" class="notice success">{{ notice }}</p>
    <PageState v-if="loading || error" :loading="loading" :error="error" @retry="load" />
    <PageState v-else-if="!filtered.length" :title="search || status ? '没有匹配的面试' : '还没有面试记录'"><button class="primary-button gold-button" @click="openCreate"><Plus :size="18" />新建面试</button></PageState>
    <div v-else class="interview-grid">
      <RouterLink v-for="item in filtered" :key="item.id" :to="`/interviews/${item.id}`" class="interview-card">
        <div class="card-meta"><span class="status-badge" :class="item.status.toLowerCase()"><MoonPhase :status="item.status" />{{ statuses[item.status] || item.status }}</span><span class="muted">#{{ item.id }}</span></div>
        <h2>{{ item.jobType }}</h2><p class="muted">{{ difficulties[item.difficulty] }} <span class="difficulty-stars" aria-hidden="true">{{ difficultyStars[item.difficulty] || '' }}</span> · {{ item.mode === 'AI' ? 'AI 模式' : '题库模式' }}</p>
        <div class="orbit-line" role="img" :aria-label="`答题进度 ${item.answeredQuestions || 0} / ${item.totalQuestions}`"><span class="orbit-dot" :class="{ done: item.status === 'FINISHED' }" :style="{ left: progressPercent(item) }"></span></div>
        <div class="card-progress"><span>{{ item.answeredQuestions || 0 }}/{{ item.totalQuestions }} 题</span></div>
        <div class="card-bottom"><span class="muted">{{ formatDate(item.createdAt) }}</span><span v-if="item.totalScore != null" class="card-score">{{ Number(item.totalScore).toFixed(1) }}<small>综合分</small></span><ArrowUpRight v-else :size="18" /></div>
      </RouterLink>
    </div>
    <AppDialog v-if="showCreate" title="新建面试" :busy="saving" @close="showCreate = false">
      <PageState v-if="loadingOptions" loading />
      <form v-else @submit.prevent="createInterview">
        <p v-if="formError" class="notice error" role="alert">{{ formError }}</p>
        <label>使用简历<select v-model="form.resumeId" name="resumeId"><option value="">不关联简历</option><option v-for="resume in resumes" :key="resume.id" :value="resume.id">{{ resume.title }}</option></select></label>
        <RouterLink v-if="!resumes.length" to="/resumes" class="text-link">创建我的第一份简历</RouterLink>
        <fieldset class="mode-field"><legend>出题方式</legend><div class="segmented-control">
          <label :class="{ active: form.mode === 'QUESTION_BANK' }"><input v-model="form.mode" type="radio" value="QUESTION_BANK" /><Library :size="17" />题库出题</label>
          <label :class="{ active: form.mode === 'AI' }"><input v-model="form.mode" type="radio" value="AI" /><Sparkles :size="17" />AI 出题</label>
        </div></fieldset>
        <label v-if="isAiMode">目标岗位<input v-model.trim="form.jobType" name="jobType" required maxlength="50" placeholder="例如：Java 后端开发" /></label>
        <label v-else>目标岗位<select v-model="form.jobType" name="jobType" required><option value="" disabled>请选择岗位</option><option v-for="job in jobs" :key="job">{{ job }}</option></select></label>
        <div class="form-row"><label>难度<select v-model="form.difficulty" name="difficulty"><option v-for="(label, key) in difficulties" :key="key" :value="key">{{ label }}</option></select></label><label>题目数量<input v-model.number="form.totalQuestions" name="totalQuestions" type="number" required min="1" :max="isAiMode ? 5 : Math.max(1, Math.min(20, availableCount))" step="1" /></label></div>
        <p class="muted">{{ isAiMode ? 'AI 将根据岗位、难度和简历生成 1–5 道题' : `题库模式 · 当前可用 ${availableCount} 道题` }}</p>
        <button class="primary-button" :disabled="saving || (!isAiMode && !availableCount)"><LoaderCircle v-if="saving" class="spin" :size="18" />{{ saving ? '正在创建…' : '创建面试' }}</button>
      </form>
    </AppDialog>
  </section>
</template>
