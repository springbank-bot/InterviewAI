import { createRouter, createWebHistory } from 'vue-router'
import { useAuth } from '../stores/auth'
import LoginView from '../views/LoginView.vue'
import InterviewListView from '../views/InterviewListView.vue'
import InterviewDetailView from '../views/InterviewDetailView.vue'
import MockInterviewView from '../views/MockInterviewView.vue'
import ResumeListView from '../views/ResumeListView.vue'
import QuestionListView from '../views/QuestionListView.vue'
import EvaluationView from '../views/EvaluationView.vue'
import AccountView from '../views/AccountView.vue'
import NotFoundView from '../views/NotFoundView.vue'
import AiCallStatsView from '../views/AiCallStatsView.vue'
import ScoreTrendView from '../views/ScoreTrendView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/interviews' },
    { path: '/login', component: LoginView, meta: { guest: true } },
    { path: '/register', component: LoginView, meta: { guest: true } },
    { path: '/interviews', component: InterviewListView, meta: { requiresAuth: true } },
    { path: '/score-trends', component: ScoreTrendView, meta: { requiresAuth: true } },
    { path: '/interviews/:id', component: InterviewDetailView, meta: { requiresAuth: true } },
    { path: '/interviews/:id/evaluation', component: EvaluationView, meta: { requiresAuth: true } },
    { path: '/practice', component: MockInterviewView, meta: { requiresAuth: true } },
    { path: '/resumes', component: ResumeListView, meta: { requiresAuth: true } },
    { path: '/questions', component: QuestionListView, meta: { requiresAuth: true } },
    { path: '/account', component: AccountView, meta: { requiresAuth: true } },
    { path: '/admin/ai-calls', component: AiCallStatsView, meta: { requiresAuth: true, requiresAdmin: true } },
    { path: '/:pathMatch(.*)*', component: NotFoundView },
  ],
})
router.beforeEach((to) => {
  const { isLoggedIn, user } = useAuth()
  if (to.meta.requiresAuth && !isLoggedIn.value) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.meta.requiresAdmin && user.value?.role !== 'ADMIN') return '/interviews'
  if (to.meta.guest && isLoggedIn.value) return '/interviews'
})
export default router
