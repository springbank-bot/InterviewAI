<script setup>
import { onMounted, onUnmounted, ref } from 'vue'

// 金色尘埃：零依赖 canvas 粒子（手法参考 particles.js / canvas-nest.js）。
// 每颗粒子缓慢上浮、水平摇曳、明暗闪烁；尊重系统减弱动态效果设置。
const canvasRef = ref(null)
const COUNT = 44
let ctx = null
let rafId = 0
let width = 0
let height = 0
let particles = []
let last = 0

function spawn(fromBottom) {
  return {
    x: Math.random() * width,
    y: fromBottom ? height + 8 : Math.random() * height,
    r: 0.6 + Math.random() * 1.5,
    rise: 7 + Math.random() * 16,
    sway: 5 + Math.random() * 16,
    freq: 0.12 + Math.random() * 0.3,
    phase: Math.random() * Math.PI * 2,
    twinkle: 0.9 + Math.random() * 1.8,
    bright: 0.18 + Math.random() * 0.5,
    warm: Math.random() < 0.7,
  }
}

function draw(t) {
  ctx.clearRect(0, 0, width, height)
  for (const p of particles) {
    const x = p.x + Math.sin(t * p.freq + p.phase) * p.sway
    const alpha = p.bright * (0.55 + 0.45 * Math.sin(t * p.twinkle + p.phase))
    if (alpha <= 0.015) continue
    ctx.beginPath()
    ctx.arc(x, p.y, p.r, 0, Math.PI * 2)
    ctx.fillStyle = p.warm
      ? `rgba(224, 199, 132, ${alpha.toFixed(3)})`
      : `rgba(244, 240, 220, ${alpha.toFixed(3)})`
    ctx.fill()
  }
}

function loop(now) {
  const t = now / 1000
  const dt = Math.min(t - last, 0.05)
  last = t
  for (const p of particles) {
    p.y -= p.rise * dt
    if (p.y < -10) Object.assign(p, spawn(true))
  }
  draw(t)
  rafId = requestAnimationFrame(loop)
}

function resize() {
  const el = canvasRef.value
  if (!el) return
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  width = el.clientWidth
  height = el.clientHeight
  if (!width || !height) return
  el.width = width * dpr
  el.height = height * dpr
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
}

onMounted(() => {
  ctx = canvasRef.value.getContext('2d')
  resize()
  particles = Array.from({ length: COUNT }, () => spawn(false))
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
    draw(0)
    return
  }
  last = performance.now() / 1000
  rafId = requestAnimationFrame(loop)
  window.addEventListener('resize', resize)
})

onUnmounted(() => {
  cancelAnimationFrame(rafId)
  window.removeEventListener('resize', resize)
})
</script>

<template>
  <canvas ref="canvasRef" class="gold-dust" aria-hidden="true"></canvas>
</template>
