export const statuses = { CREATED: '待开始', GENERATING: 'AI 生成中', GENERATION_FAILED: '生成失败', IN_PROGRESS: '进行中', FINISHED: '已完成' }
export const difficulties = { EASY: '简单', MEDIUM: '中等', HARD: '困难' }
export const difficultyStars = { EASY: '✦', MEDIUM: '✦✦', HARD: '✦✦✦' }
export function formatDate(value) {
  if (!value) return '未记录'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '未记录' : date.toLocaleString('zh-CN', { hour12: false })
}
export function errorMessage(error) {
  const data = error.response?.data
  if (typeof data?.message === 'string' && data.message) return data.message
  if (typeof data?.detail === 'string' && data.detail) return data.detail
  if (error.code === 'ECONNABORTED') return '请求超时，请稍后重试。'
  if (!error.response || typeof data === 'string') return '无法连接服务，请确认后端已启动后重试。'
  return ({ 400: '提交内容不符合要求，请检查后重试。', 401: '登录已过期，请重新登录。', 403: '没有访问权限。', 404: '记录不存在或无法访问。', 409: '记录状态已变化，请刷新后重试。', 500: '服务器处理失败，请稍后重试。', 502: 'AI 服务暂不可用，请稍后重试。' })[error.response.status] || '操作失败，请稍后重试。'
}
