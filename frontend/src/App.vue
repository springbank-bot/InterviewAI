<script setup>
import { computed, watch } from 'vue'
import { LogOut, BriefcaseBusiness, FileText, Library, UserRound, PlayCircle, ChartNoAxesCombined, TrendingUp, MoonStar } from 'lucide-vue-next'
import { useRoute, useRouter } from 'vue-router'
import { useAuth } from './stores/auth'
import { initTheme, toggleTheme } from './utils/theme'
const route = useRoute()
const router = useRouter()
const { isLoggedIn, user, logout } = useAuth()
const dreamMode = computed(() => route.meta.guest === true)
initTheme()
watch(isLoggedIn, (loggedIn) => { if (!loggedIn && route.meta.requiresAuth) router.replace('/login') })
function signOut() { logout(); router.replace('/login') }
</script>
<template>
  <div class="app-shell" :class="{ 'dream-mode': dreamMode }">
    <div v-if="!dreamMode" class="atlas-bg" aria-hidden="true"></div>
    <header class="topbar">
      <RouterLink class="brand" to="/"><span class="brand-mark"><BriefcaseBusiness :size="19" /></span>InterviewAI</RouterLink>
      <nav v-if="isLoggedIn" aria-label="主导航">
        <RouterLink to="/interviews"><BriefcaseBusiness :size="17" />面试记录</RouterLink>
        <RouterLink to="/score-trends"><TrendingUp :size="17" />成绩趋势</RouterLink>
        <RouterLink to="/practice"><PlayCircle :size="17" />模拟面试</RouterLink>
        <RouterLink to="/resumes"><FileText :size="17" />我的简历</RouterLink>
        <RouterLink to="/questions"><Library :size="17" />题库</RouterLink>
        <RouterLink v-if="user?.role === 'ADMIN'" to="/admin/ai-calls"><ChartNoAxesCombined :size="17" />AI 统计</RouterLink>
      </nav>
      <div v-if="isLoggedIn" class="account-area">
        <RouterLink to="/account" class="account-link"><UserRound :size="17" /><span>{{ user?.realName || user?.username || '我的账号' }}</span></RouterLink>
        <button class="icon-button" title="切换日间 / 夜间主题" aria-label="切换日间 / 夜间主题" @click="toggleTheme"><MoonStar :size="17" /></button>
        <button class="icon-button" title="退出登录" aria-label="退出登录" @click="signOut"><LogOut :size="18" /></button>
      </div>
    </header>
    <main id="main" class="page-content"><RouterView /></main>
    <footer class="footer">InterviewAI <span>面试练习工作台</span></footer>
  </div>
</template>
