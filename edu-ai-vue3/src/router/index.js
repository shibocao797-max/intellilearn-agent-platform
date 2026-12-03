import { t } from '@/locales'
import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '@/services/storage'

const routes = [
  { path: '/', redirect: '/chat' },
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { public: true, title: t('Sign in') } },
  { path: '/register', name: 'register', component: () => import('@/views/RegisterView.vue'), meta: { public: true, title: t('Create account') } },
  { path: '/workspace-transfer', name: 'workspaceTransfer', component: () => import('@/views/WorkspaceTransferView.vue'), meta: { public: true, title: t("Workspace migration") } },
  { path: '/chat', name: 'chat', component: () => import('@/views/ChatView.vue'), meta: { title: t("AI Chat") } },
  { path: '/profile', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: t("Learner profile") } },
  { path: '/resources', name: 'resources', component: () => import('@/views/ResourcesView.vue'), meta: { title: t("Learning resources") } },
  { path: '/quiz', name: 'quiz', component: () => import('@/views/QuizView.vue'), meta: { title: t("Quiz") } },
  { path: '/report', name: 'report', component: () => import('@/views/ReportView.vue'), meta: { title: t("Learning report") } },
  { path: '/agent-dispatch', name: 'agentDispatch', component: () => import('@/views/AgentDispatchCenterView.vue'), meta: { title: t("Agent workspace") } },
  { path: '/users', redirect: '/settings' },
  { path: '/settings', name: 'settings', component: () => import('@/views/SettingsView.vue'), meta: { title: t("Settings Center") } }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  if (to.meta.public || getToken()) {
    next()
    return
  }

  next({ path: '/login', query: { redirect: to.fullPath } })
})

router.afterEach(to => {
  document.title = to.meta.title ? `${to.meta.title} - IntelliLearn` : 'IntelliLearn'
})

export default router
