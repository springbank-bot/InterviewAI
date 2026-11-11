// 全站主题：dark 夜航（默认）/ light 羊皮纸星图。
// 沿用登录页的 dream_theme 存储，两边共享同一份偏好。
const KEY = 'dream_theme'

export function currentTheme() {
  return localStorage.getItem(KEY) === 'light' ? 'light' : 'dark'
}

export function applyTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme)
}

export function initTheme() {
  const theme = currentTheme()
  applyTheme(theme)
  return theme
}

export function toggleTheme() {
  const theme = currentTheme() === 'dark' ? 'light' : 'dark'
  localStorage.setItem(KEY, theme)
  applyTheme(theme)
  return theme
}
