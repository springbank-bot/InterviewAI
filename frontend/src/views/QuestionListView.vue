<script setup>
import { computed, onMounted, ref } from 'vue'
import { Plus, Pencil, Archive, Search, LoaderCircle } from 'lucide-vue-next'
import http from '../api/http'
import { useAuth } from '../stores/auth'
import AppDialog from '../components/AppDialog.vue'
import PageState from '../components/PageState.vue'
import { difficulties, errorMessage } from '../utils/display'
const { user } = useAuth()
const admin = computed(() => user.value?.role === 'ADMIN')
const items = ref([])
const loading = ref(true)
const error = ref('')
const keyword = ref('')
const job = ref('')
const difficulty = ref('')
const expanded = ref(null)
const editing = ref(false)
const editId = ref(null)
const removing = ref(null)
const busy = ref(false)
const formError = ref('')
const notice = ref('')
const fields = { title: '题目标题', content: '题目内容', category: '分类', jobType: '岗位', difficulty: '难度', referenceAnswer: '参考答案', keywords: '关键词' }
const blank = () => ({ title: '', content: '', category: '', jobType: '', difficulty: 'MEDIUM', referenceAnswer: '', keywords: '' })
const form = ref(blank())
const jobs = ref([])
const filtered = computed(() => items.value)
async function load() {
  loading.value = true
  error.value = ''

  try {
    const response = await http.get('/questions', {
      params: {
        keyword: keyword.value.trim() || undefined,
        jobType: job.value || undefined,
        difficulty: difficulty.value || undefined,
      },
    })

    items.value = response.data.data || []

    // 只在无筛选条件时更新完整岗位选项，避免筛选后下拉选项消失。
    if (!keyword.value.trim() && !job.value && !difficulty.value) {
      jobs.value = [...new Set(items.value.map(item => item.jobType).filter(Boolean))]
    }
  } catch (err) {
    error.value = errorMessage(err)
  } finally {
    loading.value = false
  }
}

function resetSearch() {
  keyword.value = ''
  job.value = ''
  difficulty.value = ''
  load()
}
function edit(item) {
  editId.value = item?.id || null
  form.value = item ? Object.fromEntries(Object.keys(fields).map(key => [key, item[key] || ''])) : blank()
  formError.value = ''; editing.value = true
}
async function save() {
  if (busy.value) return
  busy.value = true; formError.value = ''
  try {
    if (editId.value) await http.put(`/questions/${editId.value}`, form.value)
    else await http.post('/questions', form.value)
    editing.value = false; notice.value = '题目已保存。'; await load()
  } catch (err) { formError.value = errorMessage(err) }
  finally { busy.value = false }
}
async function disableQuestion() {
  if (busy.value) return
  busy.value = true; formError.value = ''
  try { await http.delete(`/questions/${removing.value.id}`); removing.value = null; notice.value = '题目已停用。'; await load() }
  catch (err) { formError.value = errorMessage(err) }
  finally { busy.value = false }
}
onMounted(load)
</script>
<template>
  <section class="workspace"><div class="page-moon" aria-hidden="true"></div><div class="page-heading"><div><span class="eyebrow">QUESTION BANK</span><h1>面试题库</h1><p class="muted">{{ filtered.length }} 道题目</p></div><button v-if="admin" class="primary-button gold-to-green" @click="edit()"><Plus :size="18" />新增题目</button></div>
    <form class="toolbar" @submit.prevent="load">
      <label class="search-box">
        <Search :size="18" />
        <input
          v-model="keyword"
          placeholder="搜索题目或关键词"
          aria-label="搜索题目"
        />
      </label>
      <select v-model="job" aria-label="岗位筛选">
        <option value="">全部岗位</option>
        <option v-for="value in jobs" :key="value" :value="value">{{ value }}</option>
      </select>
      <select v-model="difficulty" aria-label="难度筛选">
        <option value="">全部难度</option>
        <option v-for="(label, key) in difficulties" :key="key" :value="key">
          {{ label }}
        </option>
      </select>
      <button class="primary-button" type="submit" :disabled="loading">
        <LoaderCircle v-if="loading" :size="18" class="spin" />
        <Search v-else :size="18" />
        查询
      </button>
      <button
        class="secondary-button"
        type="button"
        :disabled="loading"
        @click="resetSearch"
      >
        重置
      </button>
    </form>
    <p v-if="notice" class="notice success" role="status">{{ notice }}</p>
    <PageState v-if="loading || error" :loading="loading" :error="error" @retry="load" /><PageState v-else-if="!filtered.length" title="没有匹配的题目" />
    <div v-else class="question-list"><article v-for="item in filtered" :key="item.id" class="question-row"><div class="section-heading"><div class="chips"><span>{{ item.jobType }}</span><span>{{ difficulties[item.difficulty] }}</span><span v-if="item.category">{{ item.category }}</span></div><div v-if="admin" class="row-actions"><button class="icon-button" title="编辑题目" aria-label="编辑题目" @click="edit(item)"><Pencil :size="17" /></button><button class="icon-button danger" title="停用题目" aria-label="停用题目" @click="removing = item; formError = ''"><Archive :size="17" /></button></div></div><h2>{{ item.title }}</h2><p class="preserve-text">{{ item.content }}</p><button class="text-button" :aria-expanded="expanded === item.id" @click="expanded = expanded === item.id ? null : item.id">{{ expanded === item.id ? '收起参考答案' : '查看参考答案' }}</button><div v-if="expanded === item.id" class="reference-answer"><p class="preserve-text">{{ item.referenceAnswer || '暂无参考答案' }}</p><p v-if="item.keywords" class="muted">关键词：{{ item.keywords }}</p></div></article></div>
    <AppDialog v-if="editing" :title="editId ? '编辑题目' : '新增题目'" :busy="busy" @close="editing = false"><form @submit.prevent="save"><label v-for="key in ['title', 'jobType', 'category', 'keywords']" :key="key">{{ fields[key] }}<input v-model.trim="form[key]" :required="['title', 'jobType'].includes(key)" :maxlength="key === 'title' ? 200 : undefined" /></label><label>难度<select v-model="form.difficulty"><option v-for="(label, key) in difficulties" :key="key" :value="key">{{ label }}</option></select></label><label>题目内容<textarea v-model="form.content" required rows="4" /></label><label>参考答案<textarea v-model="form.referenceAnswer" rows="4" /></label><p v-if="formError" class="notice error" role="alert">{{ formError }}</p><button class="primary-button" :disabled="busy"><LoaderCircle v-if="busy" class="spin" :size="18" />保存题目</button></form></AppDialog>
    <AppDialog v-if="removing" title="停用题目" :busy="busy" @close="removing = null"><p>确定停用「{{ removing.title }}」？</p><p v-if="formError" class="notice error" role="alert">{{ formError }}</p><div class="dialog-actions"><button class="secondary-button" :disabled="busy" @click="removing = null">取消</button><button class="danger-button" :disabled="busy" @click="disableQuestion">确认停用</button></div></AppDialog>
  </section>
</template>
