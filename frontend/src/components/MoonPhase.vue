<script setup>
import { computed } from 'vue'

// 面试状态 → 月相：新月=待开始，眉月=AI 生成中，月食=生成失败，弦月=进行中，满月=已完成。
const props = defineProps({ status: { type: String, required: true } })
const PHASES = {
  CREATED: 'new',
  GENERATING: 'crescent',
  GENERATION_FAILED: 'eclipse',
  IN_PROGRESS: 'half',
  FINISHED: 'full',
}
const phase = computed(() => PHASES[props.status] || 'new')
</script>

<template>
  <span class="moon-phase" :class="`phase-${phase}`" aria-hidden="true" />
</template>

<style scoped>
.moon-phase {
  width: 13px;
  height: 13px;
  border-radius: 50%;
  flex: none;
  display: inline-block;
  vertical-align: -2px;
}
.phase-new { border: 1px solid var(--ink-faint); }
.phase-crescent { border: 1px solid var(--ink-soft); box-shadow: inset 5px -1px 0 0 var(--ink-soft); animation: phase-breathe 2.4s ease-in-out infinite; }
.phase-half { border: 1px solid var(--ink-soft); background: linear-gradient(90deg, var(--ink-soft) 50%, transparent 50%); }
.phase-full { background: var(--gold); box-shadow: 0 0 7px color-mix(in srgb, var(--gold) 55%, transparent); }
.phase-eclipse { border: 1px solid var(--danger); background: var(--bg); box-shadow: 0 0 7px color-mix(in srgb, var(--danger) 45%, transparent); }
@keyframes phase-breathe { 50% { opacity: .45; } }
@media (prefers-reduced-motion: reduce) { .phase-crescent { animation: none; } }
</style>
