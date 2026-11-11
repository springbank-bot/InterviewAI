<script setup>
import { onMounted, ref } from 'vue'
import http from '../api/http'
import PageState from '../components/PageState.vue'
import { errorMessage, formatDate } from '../utils/display'
const loading = ref(true)
const error = ref('')
const summary = ref({})
const logs = ref([])
const value = (key) => summary.value[key] ?? summary.value[key.toUpperCase()] ?? 0
async function load() {
  loading.value = true; error.value = ''
  try {
    const [summaryResponse, logsResponse] = await Promise.all([
      http.get('/admin/ai-calls/summary'), http.get('/admin/ai-calls', { params: { limit: 50 } }),
    ])
    summary.value = summaryResponse.data.data || {}
    logs.value = logsResponse.data.data || []
  } catch (err) { error.value = errorMessage(err) }
  finally { loading.value = false }
}
onMounted(load)
</script>

<template>
  <section class="workspace">
    <div class="page-heading"><div><span class="eyebrow">ADMIN</span><h1>AI 调用统计</h1><p class="muted">DeepSeek 出题和评估调用记录</p></div><button class="secondary-button" :disabled="loading" @click="load">刷新</button></div>
    <PageState v-if="loading || error" :loading="loading" :error="error" @retry="load" />
    <template v-else>
      <div class="detail-stats ai-stats">
        <div><strong>{{ value('totalCalls') }}</strong><span>总调用</span></div>
        <div><strong>{{ value('successCalls') }}</strong><span>成功</span></div>
        <div><strong>{{ value('failedCalls') }}</strong><span>失败</span></div>
        <div><strong>{{ value('totalTokens') }}</strong><span>累计 Token</span></div>
        <div><strong>{{ value('averageDurationMs') }} ms</strong><span>平均耗时</span></div>
      </div>
      <div class="table-wrap">
        <table class="data-table"><thead><tr><th>时间</th><th>用途</th><th>用户</th><th>面试</th><th>模型</th><th>状态</th><th>Token</th><th>耗时</th><th>错误</th></tr></thead>
          <tbody><tr v-for="item in logs" :key="item.id"><td>{{ formatDate(item.createdAt) }}</td><td>{{ item.operation === 'QUESTION_GENERATION' ? 'AI 出题' : 'AI 评估' }}</td><td>{{ item.userId ?? '—' }}</td><td>{{ item.interviewId ?? '—' }}</td><td>{{ item.model || '—' }}</td><td><span class="status-badge" :class="item.status === 'SUCCESS' ? 'finished' : 'generation_failed'">{{ item.status === 'SUCCESS' ? '成功' : '失败' }}</span></td><td>{{ item.totalTokens ?? '—' }}</td><td>{{ item.durationMs ?? '—' }} ms</td><td class="error-cell">{{ item.errorMessage || '—' }}</td></tr>
          <tr v-if="!logs.length"><td colspan="9" class="muted">暂无 AI 调用记录</td></tr></tbody>
        </table>
      </div>
    </template>
  </section>
</template>
