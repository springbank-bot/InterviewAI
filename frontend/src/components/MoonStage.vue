<script setup>
import { ref } from 'vue'

/* 纯展示组件：星空月环（中心月球 + 12 枚月相轨道 + 日期盘），不承载任何业务逻辑 */
const SLOTS = 12
const STEP = 30
const CENTER = 195
const RADIUS = 150

const dateText = ref('')
{
  const now = new Date()
  dateText.value = `${now.getFullYear()}.${String(now.getMonth() + 1).padStart(2, '0')}.${String(now.getDate()).padStart(2, '0')}`
}

const moons = Array.from({ length: SLOTS }, (_, i) => {
  const deg = 180 - i * STEP
  const rad = (deg * Math.PI) / 180
  return {
    id: i,
    left: CENTER + Math.sin(rad) * RADIUS,
    top: CENTER - Math.cos(rad) * RADIUS,
    opacity: Math.max((1 - Math.cos(rad)) / 2, 0.14),
  }
})
</script>

<template>
  <div class="moon-stage" aria-hidden="true">
    <div class="orbit-arm"><svg width="440" height="440" viewBox="0 0 440 440"><circle cx="220" cy="220" r="214" fill="none" stroke="currentColor" stroke-opacity=".32" stroke-width="1.3" /></svg></div>
    <div class="orbit-arm slow"><svg width="512" height="512" viewBox="0 0 512 512"><circle cx="256" cy="256" r="250" fill="none" stroke="currentColor" stroke-opacity=".22" stroke-width="1" /></svg></div>
    <svg class="chart-rings" width="390" height="390" viewBox="0 0 390 390">
      <circle cx="195" cy="195" r="192" fill="none" stroke="currentColor" stroke-opacity=".4" stroke-width=".8" />
      <circle cx="195" cy="195" r="150" fill="none" stroke="currentColor" stroke-opacity=".32" stroke-width=".6" stroke-dasharray="2 5" />
      <path d="M195 3V387M3 195H387" stroke="currentColor" stroke-opacity=".22" stroke-width=".5" />
    </svg>
    <div class="date-chip"><b>{{ dateText }}</b></div>
    <div class="core"><span class="core-img"></span></div>
    <span
      v-for="m in moons"
      :key="m.id"
      class="moon"
      :style="{ left: m.left + 'px', top: m.top + 'px', opacity: m.opacity }"
    ><span class="disc" :style="{ backgroundPositionX: `calc(var(--sz) * ${-m.id})` }"></span></span>
    <div class="slot-orn"></div>
  </div>
</template>

<style scoped>
.moon-stage {
  --sz: 50px;
  --rad: 150px;
  position: relative;
  width: min(88vw, 390px);
  aspect-ratio: 1;
  flex: none;
  color: var(--dream-hair);
}
.moon-stage * { pointer-events: none; }
.orbit-arm { position: absolute; top: 50%; left: 50%; }
.orbit-arm svg { display: block; margin: -220px 0 0 -220px; animation: stage-orbit 90s linear infinite; }
.orbit-arm.slow svg { margin: -256px 0 0 -256px; width: 512px; height: 512px; animation-duration: 140s; animation-direction: reverse; }
@keyframes stage-orbit { from { transform: rotateX(62deg) rotateZ(0deg); } to { transform: rotateX(62deg) rotateZ(360deg); } }
.chart-rings { position: absolute; inset: 0; }
.core { position: absolute; top: 50%; left: 50%; width: 47%; aspect-ratio: 1; margin: -23.5% 0 0 -23.5%; border-radius: 50%; display: grid; place-items: center; }
.core::before { content: ""; position: absolute; inset: -34%; border-radius: 50%; background: radial-gradient(circle, var(--dream-glow) 0%, transparent 62%); opacity: .55; }
.core-img { width: 100%; height: 100%; border-radius: 50%; background: url('/assets/moon-center.webp') center/cover no-repeat; animation: core-spin 240s linear infinite; box-shadow: 0 0 0 1px var(--dream-hair) inset; will-change: transform; }
@keyframes core-spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
.date-chip { position: absolute; z-index: 6; left: 50%; top: calc(50% - var(--rad)); transform: translate(-50%, -50%); padding: 8px 19px; border-radius: 999px; border: 1px solid var(--dream-hair-mid); background: var(--dream-veil); -webkit-backdrop-filter: blur(10px); backdrop-filter: blur(10px); white-space: nowrap; }
.date-chip b { font-family: 'Cormorant Garamond', Georgia, serif; font-style: italic; font-weight: 600; font-size: 14.5px; letter-spacing: .14em; color: var(--dream-ink); }
.moon { position: absolute; width: var(--sz); height: var(--sz); margin: calc(var(--sz) / -2) 0 0 calc(var(--sz) / -2); }
.disc { position: absolute; inset: 0; border-radius: 50%; background-image: url('/assets/phases.webp'); background-repeat: no-repeat; background-size: calc(var(--sz) * 12) var(--sz); opacity: .9; }
.slot-orn { position: absolute; left: 50%; top: calc(50% + var(--rad)); width: 92px; height: 92px; transform: translate(-50%, -32%); background: url('/assets/orn-sucai.webp') center/contain no-repeat; opacity: .5; }
@media (prefers-reduced-motion: reduce) { .core-img, .orbit-arm svg { animation: none; } }
</style>
