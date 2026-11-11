<script setup>
import { onMounted, ref } from 'vue'
import { Plus, Pencil, Trash2, LoaderCircle, FileText } from 'lucide-vue-next'
import http from '../api/http'
import AppDialog from '../components/AppDialog.vue'
import PageState from '../components/PageState.vue'
import { errorMessage, formatDate } from '../utils/display'
const items = ref([])
const loading = ref(true)
const error = ref('')
const notice = ref('')
const editing = ref(false)
const editId = ref(null)
const removing = ref(null)
const busy = ref(false)
const formError = ref('')
const fields = { title: '简历名称', school: '毕业院校', graduationYear: '毕业年份', education: '学历', major: '专业', skills: '专业技能', workExperience: '工作经历', projectExperience: '项目经历', resumeText: '简历补充内容' }
const blank = () => Object.fromEntries(Object.keys(fields).map(key => [key, '']))
const form = ref(blank())
async function load() {
  loading.value = true; error.value = ''
  try { items.value = (await http.get('/resumes')).data.data }
  catch (err) { error.value = errorMessage(err) }
  finally { loading.value = false }
}
function edit(item) {
  editId.value = item?.id || null
  form.value = Object.fromEntries(Object.keys(fields).map(key => [key, item?.[key] || '']))
  formError.value = ''; editing.value = true
}
async function save() {
  if (busy.value) return
  busy.value = true; formError.value = ''
  try {
    const payload = { ...form.value, graduationYear: form.value.graduationYear ? Number(form.value.graduationYear) : null }
    if (editId.value) await http.put(`/resumes/${editId.value}`, payload)
    else await http.post('/resumes', payload)
    editing.value = false; notice.value = '简历已保存。'; await load()
  } catch (err) { formError.value = errorMessage(err) }
  finally { busy.value = false }
}
async function remove() {
  if (busy.value) return
  busy.value = true; formError.value = ''
  try { await http.delete(`/resumes/${removing.value.id}`); removing.value = null; notice.value = '简历已删除。'; await load() }
  catch (err) { formError.value = errorMessage(err) }
  finally { busy.value = false }
}
onMounted(load)
</script>
<template>
  <section class="workspace">
    <div class="page-moon" aria-hidden="true"></div>
    <div class="page-heading"><div><span class="eyebrow">PROFILE</span><h1>我的简历</h1><p class="muted">{{ items.length }} 份简历</p></div><button class="primary-button gold-button" @click="edit()"><Plus :size="18" />新建简历</button></div>
    <p v-if="notice" class="notice success" role="status">{{ notice }}</p>
    <PageState v-if="loading || error" :loading="loading" :error="error" @retry="load" />
    <PageState v-else-if="!items.length" title="还没有简历"><button class="primary-button gold-button" @click="edit()"><Plus :size="18" />新建简历</button></PageState>
    <div v-else class="resume-list">
      <article v-for="item in items" :key="item.id" class="resume-row">
        <FileText class="resume-icon" :size="24" /><div class="resume-content"><h2>{{ item.title }}</h2><p class="muted">{{ [item.school, item.education, item.major, item.graduationYear ? `${item.graduationYear}年毕业` : ''].filter(Boolean).join(' · ') || '未填写教育信息' }}</p><p class="clamp-text">{{ item.skills || '未填写专业技能' }}</p><small class="muted">更新于 {{ formatDate(item.updatedAt || item.createdAt) }}</small></div>
        <div class="row-actions"><button class="icon-button" title="查看与编辑简历" aria-label="查看与编辑简历" @click="edit(item)"><Pencil :size="18" /></button><button class="icon-button danger" title="删除简历" aria-label="删除简历" @click="removing = item; formError = ''"><Trash2 :size="18" /></button></div>
      </article>
    </div>
    <AppDialog v-if="editing" :title="editId ? '编辑简历' : '新建简历'" :busy="busy" @close="editing = false">
      <form @submit.prevent="save">
        <label>简历名称<input v-model.trim="form.title" required maxlength="100" /></label>
        <div class="form-row"><label>毕业院校<input v-model.trim="form.school" maxlength="100" /></label><label>毕业年份<input v-model="form.graduationYear" type="number" min="1900" max="2100" placeholder="例如：2026" /></label></div>
        <div class="form-row"><label>学历<input v-model.trim="form.education" maxlength="50" /></label><label>专业<input v-model.trim="form.major" maxlength="50" /></label></div>
        <label v-for="key in ['skills', 'workExperience', 'projectExperience', 'resumeText']" :key="key">{{ fields[key] }}<textarea v-model="form[key]" rows="3" /></label>
        <p v-if="formError" class="notice error" role="alert">{{ formError }}</p>
        <button class="primary-button" :disabled="busy"><LoaderCircle v-if="busy" class="spin" :size="18" />{{ busy ? '正在保存…' : '保存简历' }}</button>
      </form>
    </AppDialog>
    <AppDialog v-if="removing" title="删除简历" :busy="busy" @close="removing = null">
      <p>确定删除「{{ removing.title }}」？此操作无法撤销。</p><p v-if="formError" class="notice error" role="alert">{{ formError }}</p>
      <div class="dialog-actions"><button class="secondary-button" :disabled="busy" @click="removing = null">取消</button><button class="danger-button" :disabled="busy" @click="remove">{{ busy ? '正在删除…' : '确认删除' }}</button></div>
    </AppDialog>
  </section>
</template>
