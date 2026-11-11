<script setup>
import { Inbox, LoaderCircle, AlertCircle } from 'lucide-vue-next'
defineProps({ loading: Boolean, error: String, title: String })
defineEmits(['retry'])
</script>
<template>
  <div class="empty-state" :role="error ? 'alert' : 'status'">
    <LoaderCircle v-if="loading" :size="28" class="spin" />
    <AlertCircle v-else-if="error" :size="28" />
    <Inbox v-else :size="32" />
    <p>{{ loading ? '正在加载…' : error || title || '暂无记录' }}</p>
    <button v-if="error" class="secondary-button" type="button" @click="$emit('retry')">重新加载</button>
    <slot v-if="!loading && !error" />
  </div>
</template>
