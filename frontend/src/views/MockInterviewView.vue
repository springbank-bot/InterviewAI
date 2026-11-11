<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { LoaderCircle, Play } from 'lucide-vue-next'
import http from '../api/http'
import { errorMessage } from '../utils/display'
import GoldDust from '../components/GoldDust.vue'

const router = useRouter()
const starting = ref(false)
const error = ref('')

async function enter() {
  if (starting.value) return
  starting.value = true
  error.value = ''
  try {
    const response = await http.post('/interviews/practice')
    await router.push(`/interviews/${response.data.data.id}`)
  } catch (err) {
    error.value = errorMessage(err)
  } finally {
    starting.value = false
  }
}
</script>

<template>
  <section class="practice-page">
    <div class="practice-moon" aria-hidden="true"></div>
    <GoldDust />
    <div class="practice-content">
      <span class="eyebrow">PRACTICE</span>
      <h1>是否开始模拟面试练习？</h1>
      <button class="primary-button gold-button practice-enter" :disabled="starting" @click="enter">
        <LoaderCircle v-if="starting" class="spin" :size="20" />
        <Play v-else :size="20" />
        {{ starting ? '正在准备…' : '进入' }}
      </button>
      <p v-if="error" class="notice error" role="alert">{{ error }}</p>
    </div>
  </section>
</template>
