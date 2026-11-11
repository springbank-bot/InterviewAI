<script setup>
import { onMounted, ref } from 'vue'
import http from '../api/http'
import { useAuth } from '../stores/auth'
import PageState from '../components/PageState.vue'
import { errorMessage } from '../utils/display'
const { user, setUser } = useAuth()
const loading = ref(true)
const error = ref('')
async function load() {
  loading.value = true; error.value = ''
  try { setUser((await http.get('/user/me')).data.data) }
  catch (err) { error.value = errorMessage(err) }
  finally { loading.value = false }
}
onMounted(load)
</script>
<template><section class="workspace"><div class="page-heading"><div><span class="eyebrow">ACCOUNT</span><h1>我的账号</h1></div></div><PageState v-if="loading || error" :loading="loading" :error="error" @retry="load" /><dl v-else class="account-details"><div v-for="(label, key) in { username: '用户名', realName: '姓名', email: '邮箱', role: '角色' }" :key="key"><dt>{{ label }}</dt><dd>{{ key === 'role' ? user?.role === 'ADMIN' ? '管理员' : '用户' : user?.[key] || '未填写' }}</dd></div></dl></section></template>
