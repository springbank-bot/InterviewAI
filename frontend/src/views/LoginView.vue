<script setup>
import { computed, ref } from 'vue'
import { ArrowRight, Eye, EyeOff, LoaderCircle, MoonStar } from 'lucide-vue-next'
import { useRoute, useRouter } from 'vue-router'
import { login, register } from '../api/auth'
import { useAuth } from '../stores/auth'
import { errorMessage } from '../utils/display'
import { currentTheme, applyTheme, toggleTheme } from '../utils/theme'
import MoonStage from '../components/MoonStage.vue'
const route = useRoute()
const router = useRouter()
const { setToken, setUser } = useAuth()
const registering = computed(() => route.path === '/register')
const busy = ref(false)
const error = ref('')
const visible = ref(false)
const form = ref({ username: '', password: '', confirm: '', realName: '', email: '' })
const dreamTheme = ref(currentTheme())
applyTheme(dreamTheme.value)
function toggleDreamTheme() {
  dreamTheme.value = toggleTheme()
}
async function submit() {
  if (busy.value) return
  error.value = ''
  if (registering.value && form.value.password !== form.value.confirm) { error.value = '两次输入的密码不一致。'; return }
  busy.value = true
  try {
    if (registering.value) {
      const { confirm, ...payload } = form.value
      await register(payload)
      form.value.password = ''; form.value.confirm = ''
      await router.replace({ path: '/login', query: { registered: '1' } })
    } else {
      const { data } = await login({ username: form.value.username.trim(), password: form.value.password })
      if (!data.token) throw new Error('Missing token')
      setUser(data.data); setToken(data.token)
      const next = route.query.redirect
      await router.replace(typeof next === 'string' && next.startsWith('/') && !next.startsWith('//') ? next : '/interviews')
    }
  } catch (err) { error.value = errorMessage(err) }
  finally { busy.value = false }
}
</script>
<template>
  <div class="dream-bg" aria-hidden="true"></div>
  <button type="button" class="dream-theme" :aria-label="dreamTheme === 'dark' ? '切换到浅色主题' : '切换到深色主题'" @click="toggleDreamTheme"><MoonStar :size="16" /></button>
  <section class="auth-layout dream-auth">
    <div class="auth-title"><span class="eyebrow">INTERVIEW WORKSPACE</span><h1>InterviewAI</h1></div>
    <div class="dream-zone">
      <div class="auth-panel">
        <div class="auth-tabs"><RouterLink to="/login">登录</RouterLink><RouterLink to="/register">注册</RouterLink></div>
        <h2>{{ registering ? '创建账号' : '欢迎回来' }}</h2>
        <p v-if="route.query.registered && !registering" class="notice success" role="status">注册成功，请登录。</p>
        <form @submit.prevent="submit">
          <label>用户名<input v-model.trim="form.username" name="username" required :minlength="registering ? 3 : undefined" maxlength="50" autocomplete="username" /></label>
          <template v-if="registering"><label>姓名（选填）<input v-model.trim="form.realName" name="realName" maxlength="50" autocomplete="name" /></label><label>邮箱（选填）<input v-model.trim="form.email" name="email" type="email" maxlength="100" autocomplete="email" /></label></template>
          <label>密码<span class="password-field"><input v-model="form.password" name="password" :type="visible ? 'text' : 'password'" required :minlength="registering ? 6 : undefined" :maxlength="registering ? 32 : undefined" :autocomplete="registering ? 'new-password' : 'current-password'" /><button type="button" class="icon-button" :title="visible ? '隐藏密码' : '显示密码'" :aria-label="visible ? '隐藏密码' : '显示密码'" @click="visible = !visible"><EyeOff v-if="visible" :size="18" /><Eye v-else :size="18" /></button></span></label>
          <label v-if="registering">确认密码<input v-model="form.confirm" name="confirmPassword" type="password" required minlength="6" maxlength="32" autocomplete="new-password" /></label>
          <p v-if="error" class="notice error" role="alert">{{ error }}</p>
          <button class="primary-button gold-hover" :disabled="busy"><LoaderCircle v-if="busy" class="spin" :size="18" />{{ busy ? '正在提交…' : registering ? '创建账号' : '登录' }}<ArrowRight v-if="!busy" :size="18" /></button>
        </form>
      </div>
      <MoonStage />
    </div>
  </section>
</template>
