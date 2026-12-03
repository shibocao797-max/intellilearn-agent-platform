<template>
  <div
    class="app-shell"
    :class="{
      'sidebar-collapsed': sidebarCollapsed,
      'sidebar-resizing': sidebarDragging,
      'mobile-nav-open': mobileNavOpen
    }"
    :style="shellStyle"
  >
    <aside
      ref="sideNavRef"
      id="primary-navigation"
      class="side-nav"
      :class="{ collapsed: sidebarCollapsed, 'mobile-open': mobileNavOpen }"
      :inert="isMobileViewport && !mobileNavOpen"
      @click="handleSideNavClick"
    >
      <div class="side-nav-head">
        <div class="brand-block">
          <div class="brand-mark">
            <img :src="brandLogo" alt="" aria-hidden="true" />
          </div>
          <div>
            <h1>IntelliLearn</h1>
          </div>
        </div>
        <button
          class="panel-toggle-button"
          type="button"
          aria-label="Collapse left column"
          title="Collapse left column"
          @click="handleSidebarToggle"
        >
          <span class="material-symbols-outlined">chevron_left</span>
        </button>
      </div>

      <button class="new-session" type="button" @click="handleCreateSession">
        <span class="material-symbols-outlined">add</span>
        New session
      </button>

      <nav class="nav-section nav-main">
        <RouterLink
          v-for="item in visibleMainNav"
          :key="item.path"
          :to="item.path"
          class="nav-link"
          :class="{ active: isMainNavActive(item) }"
        >
          <span class="material-symbols-outlined" :class="{ filled: isMainNavActive(item) }">
            {{ item.icon }}
          </span>
          <span>{{ item.label }}</span>
        </RouterLink>
      </nav>

      <section class="projects-section">
        <div class="sidebar-section-head">
          <span>Projects</span>
          <button class="mini-icon-button" type="button" title="New project" @click="openCreateProjectDialog">
            <span class="material-symbols-outlined">add</span>
          </button>
        </div>

        <div v-if="!projectTree.length" class="project-empty">
          <strong>No projects yet</strong>
          <p>Your saved sessions will appear here.</p>
        </div>

        <div v-else class="projects-list">
          <article v-for="project in projectTree" :key="project.id" class="project-card">
            <div
              class="project-row"
              :class="{ active: activeProjectId === project.id }"
              @contextmenu.prevent.stop="openContextMenu($event, { type: 'project', projectId: project.id })"
            >
              <button type="button" class="project-main-button" @click="handleProjectClick(project)">
                <div class="project-row-main">
                  <span class="material-symbols-outlined project-chevron">
                    {{ project.collapsed ?'chevron_right' : 'expand_more' }}
                  </span>
                  <span class="material-symbols-outlined filled">folder_open</span>
                  <strong>{{ project.name }}</strong>
                </div>
              </button>
              <button
                type="button"
                class="project-action-button"
                :title="`New session in ${project.name}`"
                @pointerdown.stop
                @click.stop="createSessionInProject(project.id)"
              >
                <span class="material-symbols-outlined">add</span>
              </button>
            </div>

            <div v-if="!project.collapsed" class="session-list">
              <button
                v-for="session in project.sessions"
                :key="session.sessionId"
                type="button"
                class="session-row"
                :class="{ active: activeSessionId === session.sessionId }"
                @click="openSession(project.id, session.sessionId)"
                @contextmenu.prevent.stop="
                  openContextMenu($event, {
                    type: 'session',
                    projectId: project.id,
                    sessionId: session.sessionId
                  })
                "
              >
                <span class="session-title">{{ session.displayTitle }}</span>
                <small>{{ session.lastActiveLabel || 'Just created' }}</small>
              </button>
            </div>
          </article>
        </div>
      </section>

      <nav class="nav-section nav-footer">
        <div class="settings-dock" :class="{ active: isSettingsRoute }">
          <RouterLink
            class="nav-link settings-trigger"
            :class="{ active: isSettingsRoute }"
            :to="{ name: 'settings', query: { section: 'settings' } }"
          >
            <span class="material-symbols-outlined" :class="{ filled: isSettingsRoute }">settings</span>
            <span>Settings</span>
          </RouterLink>

          <div class="settings-flyout" role="menu" aria-label="Settings submenu">
            <RouterLink
              v-for="item in settingsLinks"
              :key="item.section"
            :to="{ name: 'settings', query: { section: item.section } }"
              class="settings-link"
              :class="{ active: isSettingsNavActive(item) }"
              role="menuitem"
            >
              <span class="material-symbols-outlined">{{ item.icon }}</span>
              <span>{{ item.label }}</span>
            </RouterLink>
          </div>
        </div>
      </nav>
    </aside>

    <button
      v-if="mobileNavOpen"
      class="mobile-nav-scrim"
      type="button"
      aria-label="Close navigation menu"
      @click="closeMobileNav"
    ></button>

    <button
      v-if="sidebarCollapsed"
      class="edge-restore-button edge-restore-left"
      type="button"
      aria-label="Expand the left column"
      title="Expand the left column"
      @click="expandSidebar"
    >
      <span class="material-symbols-outlined">chevron_right</span>
    </button>

    <div
      v-if="!sidebarCollapsed"
      class="layout-resize-handle sidebar-resize-handle"
      role="separator"
      aria-orientation="vertical"
      aria-label="Adjust left column width"
      @pointerdown.prevent.stop="startSidebarResize"
    ></div>

    <div class="workspace">
      <header class="top-nav">
        <button
          ref="mobileMenuButtonRef"
          class="mobile-menu"
          type="button"
          :aria-label="mobileNavOpen ?'Close navigation menu' : 'Open navigation menu'"
          aria-controls="primary-navigation"
          :aria-expanded="mobileNavOpen"
          @click="toggleMobileNav"
        >
          <span class="material-symbols-outlined">menu</span>
        </button>
        <div class="top-title" aria-label="IntelliLearn">
          <span class="top-title-name">IntelliLearn</span>
        </div>
        <div class="top-actions" :class="{ 'has-runtime-task': runtimeIndicator }">
          <button
            v-if="runtimeIndicator"
            class="task-runtime-indicator"
            :class="runtimeIndicator.tone"
            type="button"
            :title="runtimeIndicator.detail"
            :aria-label="`${runtimeIndicator.label}. ${runtimeIndicator.detail}`"
            @click="openAgentDispatchCenter"
          >
            <span class="material-symbols-outlined" aria-hidden="true">
              {{ runtimeIndicator.icon }}
            </span>
            <span class="task-runtime-label">{{ runtimeIndicator.label }}</span>
          </button>
          <div v-if="showNotifications" class="notice-menu" @click.stop>
            <button
              class="icon-button notice-trigger"
              type="button"
              title="Notifications"
              aria-label="Notifications"
              :aria-expanded="notificationsOpen"
              @click="toggleNotifications"
            >
              <span class="material-symbols-outlined">notifications_active</span>
              <span v-if="unreadNotificationCount" class="notice-badge">{{ unreadNotificationCount > 99 ?'99+' : unreadNotificationCount }}</span>
            </button>
            <section v-if="notificationsOpen" class="notice-popover" aria-label="Recent notifications">
              <header class="notice-popover-head">
                <div><strong>Recent notifications</strong><small>{{ unreadNotificationCount ?`${unreadNotificationCount} unread items` : 'All read' }}</small></div>
                <button type="button" class="notice-mark-all" :disabled="!unreadNotificationCount || markingAllNotifications" @click="markAllNotificationsRead">
                  {{ markingAllNotifications ?'Marking.' : 'Mark all as read' }}
                </button>
              </header>
              <div v-if="notificationsLoading" class="notice-state">Loading notifications.</div>
              <div v-else-if="notificationError" class="notice-state error">{{ notificationError }}</div>
              <div v-else-if="!notifications.length" class="notice-state">No notifications</div>
              <div v-else class="notice-list">
                <article v-for="notice in notifications" :key="notice.noticeId" class="notice-item" :class="{ unread: !notice.isRead }">
                  <button type="button" class="notice-content" :disabled="notice.isRead || noticeMarkingId === notice.noticeId" @click="markNotificationRead(notice)">
                    <span class="notice-title-row"><strong>{{ notice.noticeTitle }}</strong><i v-if="!notice.isRead"></i></span>
                    <span>{{ notice.noticeType === '2' ?'Announcement' : 'Notifications' }}</span>
                    <small>{{ formatNoticeTime(notice.createTime) }}</small>
                  </button>
                  <div class="notice-actions">
                    <button v-if="!notice.isRead" type="button" class="notice-read-button" :disabled="noticeMarkingId === notice.noticeId" @click="markNotificationRead(notice)">
                      {{ noticeMarkingId === notice.noticeId ?'Processing' : 'Mark as read' }}
                    </button>
                    <button
                      type="button"
                      class="notice-delete-button"
                      :disabled="noticeDeletingId === notice.noticeId"
                      :title="noticeDeletingId === notice.noticeId ?'Deleting' : 'Remove from my notifications'"
                      :aria-label="noticeDeletingId === notice.noticeId ?'Deleting notification' : `Remove from my notifications: ${notice.noticeTitle}`"
                      @click="hideNotification(notice)"
                    >
                      <span class="material-symbols-outlined">delete</span>
                    </button>
                  </div>
                </article>
              </div>
            </section>
          </div>
          <button class="icon-button sync-button" type="button" :disabled="syncing" :title="syncing ?'Synchronizing' : 'Synchronize workspace'" :aria-label="syncing ?'Synchronizing' : 'Synchronize workspace'" @click="syncWorkspace">
            <span class="material-symbols-outlined" :class="{ spin: syncing }">sync</span>
          </button>
          <button v-if="showAgentDispatch && route.name !== 'agentDispatch'" class="icon-button dispatch-icon-button" type="button" title="Open agent workspace" aria-label="Open agent workspace" @click="openAgentDispatchCenter">
            <span class="material-symbols-outlined">account_tree</span>
          </button>
          <button v-if="showAgentDispatch && route.name !== 'agentDispatch'" class="agent-dispatch" type="button" @click="openAgentDispatchCenter">
            <span class="material-symbols-outlined filled">account_tree</span>
            Agent workspace
          </button>
          <span v-if="syncStatus" class="sync-status" :class="syncStatusTone">{{ syncStatus }}</span>
        </div>
      </header>

      <p
        class="shell-task-status-announcement"
        role="status"
        aria-live="polite"
        aria-atomic="true"
      >
        {{ taskStatusAnnouncement }}
      </p>

      <main class="workspace-main">
        <slot />
      </main>
    </div>

    <div
      v-if="contextMenu"
      class="sidebar-context-menu"
      :style="{ left: `${contextMenu.x}px`, top: `${contextMenu.y}px` }"
      @click.stop
    >
      <button type="button" @click="openRenameDialogFromMenu">
        <span class="material-symbols-outlined">edit</span>
        <span>{{ contextMenu.type === 'project' ?'Rename project' : 'Rename session' }}</span>
      </button>
      <button type="button" class="danger" @click="deleteFromMenu">
        <span class="material-symbols-outlined">delete</span>
        <span>{{ contextMenu.type === 'project' ?'Delete project' : 'Delete session' }}</span>
      </button>
    </div>

    <div v-if="editorDialog.open" class="dialog-scrim" @click="closeEditorDialog">
      <section class="dialog-card" @click.stop>
        <header>
          <h3>{{ dialogTitle }}</h3>
          <button class="icon-button" type="button" @click="closeEditorDialog">
            <span class="material-symbols-outlined">close</span>
          </button>
        </header>

        <label class="field">
          <span>{{ editorDialog.mode === 'rename-session' ?'session name' : 'Project name' }}</span>
          <input
            v-model.trim="editorDialog.value"
            class="control"
            :placeholder="editorDialog.mode === 'create-project' ?'e.g.: AI+Learn' : 'Enter new name'"
          />
        </label>

        <footer class="dialog-actions">
          <button class="ghost-button" type="button" @click="closeEditorDialog">Cancel</button>
          <button class="primary-button dialog-submit" type="button" @click="submitEditorDialog">Confirm</button>
        </footer>
      </section>
    </div>

    <div v-if="deleteDialog.open" class="dialog-scrim delete-dialog-scrim" @click.self="closeDeleteDialog">
      <section class="dialog-card delete-dialog" role="dialog" aria-modal="true" aria-labelledby="delete-dialog-title">
        <div class="delete-dialog-icon" aria-hidden="true">
          <span class="material-symbols-outlined">delete_forever</span>
        </div>
        <header>
          <h3 id="delete-dialog-title">{{ deleteDialogTitle }}</h3>
        </header>
        <p>{{ deleteDialogDescription }}</p>
        <p v-if="deleteDialog.error" class="delete-dialog-error">{{ deleteDialog.error }}</p>
        <footer class="dialog-actions">
          <button class="ghost-button" type="button" :disabled="deleteDialog.submitting" @click="closeDeleteDialog">Cancel</button>
          <button class="danger-button" type="button" :disabled="deleteDialog.submitting" @click="confirmDelete">
            {{ deleteDialog.submitting ?'Deleting' : 'Confirm deletion' }}
          </button>
        </footer>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { systemApi } from '@/services/api'
import { useWorkspaceStore } from '@/stores/workspace'
import { usePreferencesStore } from '@/stores/preferences'
import { useTaskRuntimeStore } from '@/stores/taskRuntime'
import { sanitizeDisplayText } from '@/utils/format'
import brandLogo from '@/assets/brand/intellilearn-logo.svg'

const SIDEBAR_LAYOUT_KEY_PREFIX = 'eduai-sidebar-layout-v1'
const SIDEBAR_MIN_WIDTH = 180
const SIDEBAR_MAX_WIDTH = 460

const route = useRoute()
const router = useRouter()
const workspace = useWorkspaceStore()
const preferences = usePreferencesStore()
const taskRuntime = useTaskRuntimeStore()
const preferencesInitialized = computed(() => preferences.state.initialized)

const projectTree = computed(() => workspace.projectTree.value)
const activeProjectId = computed(() => workspace.state.activeProjectId)
const activeSessionId = computed(() => workspace.state.activeSessionId)
const isSettingsRoute = computed(() => route.path === '/settings')
const dialogTitle = computed(() => {
  if (editorDialog.mode === 'create-project') return 'New project'
  if (editorDialog.mode === 'rename-project') return 'Rename project'
  return 'Rename session'
})
const deleteDialogTitle = computed(() => deleteDialog.type === 'project' ?'Delete project' : 'Delete session')
const deleteDialogDescription = computed(() => {
  if (deleteDialog.type === 'project') {
    return deleteDialog.sessionCount
      ?`Delete project“${deleteDialog.targetName}”after, under the project ${deleteDialog.sessionCount} conversations will also be deleted. This action cannot be undone.`
      : `Delete project“${deleteDialog.targetName}”?This action cannot be undone.`
  }
  return `Confirm to delete session“${deleteDialog.targetName}”?This action cannot be undone.`
})
const shellStyle = computed(() => ({
  '--sidebar-runtime-width': `${sidebarCollapsed.value ? 0 : sidebarWidth.value}px`
}))

const contextMenu = ref(null)
const sidebarWidth = ref(320)
const sidebarCollapsed = ref(false)
const sidebarDragging = ref(false)
const mobileNavOpen = ref(false)
const sideNavRef = ref(null)
const mobileMenuButtonRef = ref(null)
const isMobileViewport = ref(typeof window !== 'undefined' && window.innerWidth <= 1024)
const notificationsOpen = ref(false)
const notificationsLoading = ref(false)
const notificationError = ref('')
const notifications = ref([])
const unreadNotificationCount = ref(0)
const noticeMarkingId = ref(null)
const noticeDeletingId = ref(null)
const markingAllNotifications = ref(false)
const syncing = ref(false)
const syncStatus = ref('')
const syncStatusTone = ref('')
const editorDialog = reactive({
  open: false,
  mode: 'create-project',
  projectId: '',
  sessionId: '',
  value: ''
})
const deleteDialog = reactive({
  open: false,
  type: '',
  projectId: '',
  sessionId: '',
  targetName: '',
  sessionCount: 0,
  submitting: false,
  error: ''
})

const mainNav = [
  { path: '/chat', label: 'Chat', icon: 'chat' },
  { path: '/agent-dispatch', label: 'Agent workspace', icon: 'account_tree' },
  { path: '/profile', label: 'Profile', icon: 'person' },
  { path: '/resources', label: 'Resources', icon: 'article' },
  { path: '/quiz', label: 'Quiz', icon: 'quiz' },
  { path: '/report', label: 'Report', icon: 'analytics' }
]

const NAV_BY_KEY = new Map([
  ['chat', mainNav[0]],
  ['agent-dispatch', mainNav[1]],
  ['profile', mainNav[2]],
  ['resources', mainNav[3]],
  ['quiz', mainNav[4]],
  ['report', mainNav[5]]
])
const FOCUS_MENU_KEYS = new Set(['chat', 'resources', 'quiz', 'report'])

function normalizeMenuKey(value) {
  const key = String(value || '').trim()
  if (NAV_BY_KEY.has(key)) return key
  return [...NAV_BY_KEY.entries()].find(([, item]) => item.path === key)?.[0] || ''
}

const visibleMainNav = computed(() => {
  if (!preferencesInitialized.value) return mainNav

  const configuredKeys = Array.isArray(preferences.visibleMenuKeys.value)
    ? preferences.visibleMenuKeys.value.map(normalizeMenuKey).filter(Boolean)
    : [...NAV_BY_KEY.keys()]
  const allowedKeys = preferences.focusMode.value
    ? configuredKeys.filter(key => FOCUS_MENU_KEYS.has(key))
    : configuredKeys
  const orderedKeys = allowedKeys.includes('chat')
    ? [...new Set(allowedKeys)]
    : ['chat', ...new Set(allowedKeys)]

  // Preference order controls the sidebar, while chat remains an always-available learning entry.
  return orderedKeys.map(key => NAV_BY_KEY.get(key)).filter(Boolean)
})
const showNotifications = computed(() => !preferencesInitialized.value || (preferences.notificationsEnabled.value && !preferences.focusMode.value))
const showAgentDispatch = computed(() => !preferencesInitialized.value || !preferences.focusMode.value)
const autoSyncEnabled = computed(() => preferencesInitialized.value && preferences.autoSyncEnabled.value)
const activeRuntimeTask = computed(() => {
  const sessionTask = taskRuntime.taskForSession(activeSessionId.value)
  if (sessionTask && isRuntimeTaskActive(sessionTask)) return sessionTask

  return Object.values(taskRuntime.state.tasks)
    .filter(isRuntimeTaskActive)
    .sort((a, b) => Date.parse(b.updatedAt || b.createdAt || '') - Date.parse(a.updatedAt || a.createdAt || ''))[0] || null
})
const announcedTaskId = ref('')
const announcementTask = computed(() => activeRuntimeTask.value || taskRuntime.state.tasks[announcedTaskId.value] || null)
const runtimeIndicator = computed(() => {
  const task = activeRuntimeTask.value
  if (!task) return null

  if (task.connectionStatus === 'reconnecting' || taskRuntime.state.connectionStatus === 'reconnecting') {
    return {
      tone: 'reconnecting',
      icon: 'sync_problem',
      label: 'Reconnecting',
      detail: 'The task is still executing on the server, Restoring status connection.'
    }
  }

  if (task._finalizationPending) {
    return {
      tone: 'running',
      icon: 'sync',
      label: 'Task ending synchronization in progress',
      detail: `Task ${String(task.taskId || '').slice(0, 8)} Completing the final state.`
    }
  }

  if (String(task.status).toUpperCase() === 'CANCELLING') {
    return {
      tone: 'cancelling',
      icon: 'pending_actions',
      label: 'Canceling task',
      detail: `Task ${task.taskId.slice(0, 8)} Waiting for cancellation receipt.`
    }
  }

  const runningCount = Object.values(task.progressByAgent || {})
    .filter(progress => ['RUNNING', 'GENERATING', 'PROCESSING', 'REVISING', 'IN_PROGRESS'].includes(String(progress?.status || '').toUpperCase()))
    .length
  return {
    tone: 'running',
    icon: 'progress_activity',
    label: runningCount ?`${runningCount}  Agent Collaborating` : 'Learning task is being executed',
    detail: `Task ${String(task.taskId || '').slice(0, 8)}, View task activity.`
  }
})
const taskStatusAnnouncement = computed(() => {
  const task = announcementTask.value
  if (!task) {
    if (taskRuntime.state.connectionStatus === 'connecting') return 'Connecting to task service.'
    return taskRuntime.state.connectionStatus === 'reconnecting' ?'Task connection is being restored.' : ''
  }

  const taskLabel = String(task.taskId || '').slice(0, 8) || 'Current task'
  if (taskRuntime.state.connectionStatus === 'connecting') return `Task ${taskLabel} Connecting to task service.`
  if (task.connectionStatus === 'reconnecting' || taskRuntime.state.connectionStatus === 'reconnecting') {
    return `Task ${taskLabel} Connection is recovering, The server task is still executing.`
  }
  if (task._finalizationPending) return `Task ${taskLabel} Finished, Synchronizing final state.`

  const statusLabels = {
    CREATED: 'Created',
    ACCEPTED: 'Received',
    PENDING: 'Waiting for execution',
    QUEUED: 'Queuing',
    RUNNING: 'Running',
    PROCESSING: 'Processing',
    IN_PROGRESS: 'Running',
    CANCELLING: 'Canceling',
    SUCCEEDED: 'Completed',
    COMPLETED: 'Completed',
    SUCCESS: 'Completed',
    DONE: 'Completed',
    FAILED: 'Failed',
    ERROR: 'Failed',
    CANCELLED: 'Canceled'
  }
  const status = String(task.status || '').toUpperCase()
  const phase = task.currentPhase ?`, Current stage ${task.currentPhase}` : ''
  const error = statusLabels[status] === 'Failed' && task.error ?`, ${sanitizeDisplayText(task.error)}` : ''
  return `Task ${taskLabel}${statusLabels[status] || 'Status updated'}${phase}${error}.`
})

const settingsLinks = [
  { section: 'user', label: 'My account', icon: 'account_circle' },
  { section: 'menu', label: 'Menu', icon: 'segment' },
  { section: 'settings', label: 'Preferences', icon: 'settings' }
]

let stopSidebarDrag = null
let syncStatusTimer = null
let autoSyncTimer = null

async function toggleNotifications() {
  if (!showNotifications.value) return
  notificationsOpen.value = !notificationsOpen.value
  if (notificationsOpen.value) await loadNotifications()
}

async function loadNotifications() {
  if (!showNotifications.value) return
  notificationsLoading.value = true
  notificationError.value = ''
  try {
    const response = await systemApi.noticesTop()
    const rows = Array.isArray(response?.data) ? response.data : Array.isArray(response) ? response : []
    notifications.value = rows.map(notice => ({
      noticeId: notice.noticeId,
      noticeTitle: notice.noticeTitle || 'Unnamed notification',
      noticeType: notice.noticeType || '',
      createTime: notice.createTime || '',
      isRead: Boolean(notice.isRead)
    }))
    const serverUnread = Number(response?.unreadCount)
    unreadNotificationCount.value = Number.isFinite(serverUnread)
      ? Math.max(0, serverUnread)
      : notifications.value.filter(notice => !notice.isRead).length
  } catch (error) {
    notificationError.value = error?.message || 'Notification loading failed, Please try again later.'
  } finally {
    notificationsLoading.value = false
  }
}

async function markNotificationRead(notice) {
  if (!notice?.noticeId || notice.isRead || noticeMarkingId.value === notice.noticeId) return
  noticeMarkingId.value = notice.noticeId
  try {
    await systemApi.markNoticeRead(notice.noticeId)
    notice.isRead = true
    unreadNotificationCount.value = Math.max(0, unreadNotificationCount.value - 1)
  } catch (error) {
    notificationError.value = error?.message || 'Mark read failed, Please retry.'
  } finally {
    noticeMarkingId.value = null
  }
}

async function markAllNotificationsRead() {
  const ids = notifications.value.filter(notice => !notice.isRead).map(notice => notice.noticeId).filter(Boolean)
  if (!ids.length || markingAllNotifications.value) return
  markingAllNotifications.value = true
  try {
    await systemApi.markAllNoticesRead(ids)
    notifications.value.forEach(notice => { notice.isRead = true })
    unreadNotificationCount.value = 0
  } catch (error) {
    notificationError.value = error?.message || 'Mark all as read failed, Please retry.'
  } finally {
    markingAllNotifications.value = false
  }
}

async function hideNotification(notice) {
  if (!notice?.noticeId || noticeDeletingId.value === notice.noticeId) return
  noticeDeletingId.value = notice.noticeId
  notificationError.value = ''
  try {
    await systemApi.hideNotice(notice.noticeId)
    const wasUnread = !notice.isRead
    notifications.value = notifications.value.filter(item => item.noticeId !== notice.noticeId)
    if (wasUnread) unreadNotificationCount.value = Math.max(0, unreadNotificationCount.value - 1)
    await loadNotifications()
  } catch (error) {
    notificationError.value = error?.message || 'Failed to delete notification, Please retry.'
  } finally {
    noticeDeletingId.value = null
  }
}

function formatNoticeTime(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return date.toLocaleString('en-US', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

async function syncWorkspace({ silent = false } = {}) {
  if (syncing.value) return
  syncing.value = true
  if (!silent) syncStatus.value = ''
  try {
    await workspace.refreshWorkspace()
    if (!silent) setSyncStatus('Workspace and session lists synchronized', 'success')
  } catch (error) {
    if (!silent) setSyncStatus(error?.message || 'Synchronization failed, Please try again later.', 'error')
  } finally {
    syncing.value = false
  }
}

function configureAutoSync() {
  if (autoSyncTimer) {
    window.clearInterval(autoSyncTimer)
    autoSyncTimer = null
  }
  if (!autoSyncEnabled.value) return
  autoSyncTimer = window.setInterval(() => syncWorkspace({ silent: true }), 10 * 60 * 1000)
}

function handleWindowFocus() {
  if (autoSyncEnabled.value) syncWorkspace({ silent: true })
  if (activeSessionId.value) taskRuntime.refreshActiveTasks(activeSessionId.value)
}

function isRuntimeTaskActive(task) {
  return ['CREATED', 'ACCEPTED', 'PENDING', 'QUEUED', 'RUNNING', 'PROCESSING', 'IN_PROGRESS', 'CANCELLING']
    .includes(String(task?.status || '').toUpperCase()) || Boolean(task?._finalizationPending)
}

function setSyncStatus(message, tone) {
  syncStatus.value = message
  syncStatusTone.value = tone
  if (syncStatusTimer) window.clearTimeout(syncStatusTimer)
  syncStatusTimer = window.setTimeout(() => {
    syncStatus.value = ''
    syncStatusTone.value = ''
  }, 3200)
}

async function handleCreateSession() {
  await workspace.createSessionInActiveProject()
  closeContextMenu()
  closeMobileNav()
  router.push('/chat')
}

async function createSessionInProject(projectId) {
  workspace.selectProject(projectId)
  await workspace.createSessionInActiveProject()
  closeContextMenu()
  router.push('/chat')
}

function handleProjectClick(project) {
  if (activeProjectId.value === project.id && !project.collapsed) {
    workspace.toggleProject(project.id)
    return
  }

  workspace.selectProject(project.id)
}

function openSession(projectId, sessionId) {
  workspace.selectSession(projectId, sessionId)
  closeContextMenu()
  router.push('/chat')
}

function openCreateProjectDialog() {
  closeContextMenu()
  editorDialog.open = true
  editorDialog.mode = 'create-project'
  editorDialog.projectId = ''
  editorDialog.sessionId = ''
  editorDialog.value = ''
}

function openRenameDialogFromMenu() {
  if (!contextMenu.value) return

  editorDialog.open = true
  editorDialog.mode = contextMenu.value.type === 'project' ?'rename-project' : 'rename-session'
  editorDialog.projectId = contextMenu.value.projectId || ''
  editorDialog.sessionId = contextMenu.value.sessionId || ''
  editorDialog.value = resolveCurrentName()
  closeContextMenu()
}

function deleteFromMenu() {
  if (!contextMenu.value) return

  if (contextMenu.value.type === 'project') {
    const targetProject = projectTree.value.find(item => item.id === contextMenu.value.projectId)
    openDeleteDialog({
      type: 'project',
      projectId: contextMenu.value.projectId,
      targetName: targetProject?.name || 'Unnamed project',
      sessionCount: targetProject?.sessions?.length || 0
    })
    return
  }

  const session = projectTree.value
    .flatMap(project => project.sessions)
    .find(item => item.sessionId === contextMenu.value.sessionId)
  openDeleteDialog({
    type: 'session',
    sessionId: contextMenu.value.sessionId,
    targetName: session?.displayTitle || 'Current session'
  })
}

function openDeleteDialog(payload) {
  deleteDialog.open = true
  deleteDialog.type = payload.type
  deleteDialog.projectId = payload.projectId || ''
  deleteDialog.sessionId = payload.sessionId || ''
  deleteDialog.targetName = payload.targetName || ''
  deleteDialog.sessionCount = payload.sessionCount || 0
  deleteDialog.submitting = false
  deleteDialog.error = ''
  closeContextMenu()
}

function closeDeleteDialog(force = false) {
  if (deleteDialog.submitting && !force) return
  deleteDialog.open = false
  deleteDialog.type = ''
  deleteDialog.projectId = ''
  deleteDialog.sessionId = ''
  deleteDialog.targetName = ''
  deleteDialog.sessionCount = 0
  deleteDialog.error = ''
}

async function confirmDelete() {
  if (!deleteDialog.open || deleteDialog.submitting) return
  deleteDialog.submitting = true
  deleteDialog.error = ''
  try {
    if (deleteDialog.type === 'project') {
      await workspace.deleteProject(deleteDialog.projectId)
    } else {
      await workspace.deleteSession(deleteDialog.sessionId)
    }
    closeDeleteDialog(true)
    router.push('/chat')
  } catch (error) {
    deleteDialog.error = error?.message || (deleteDialog.type === 'project' ?'Could not delete project, Please try again later.' : 'Failed to delete session, Please try again later.')
  } finally {
    deleteDialog.submitting = false
  }
}

function closeEditorDialog() {
  editorDialog.open = false
  editorDialog.projectId = ''
  editorDialog.sessionId = ''
  editorDialog.value = ''
}

function submitEditorDialog() {
  const value = editorDialog.value.trim()
  if (!value) return

  if (editorDialog.mode === 'create-project') {
    workspace.createProject(value)
    closeEditorDialog()
    return
  }

  if (editorDialog.mode === 'rename-project') {
    workspace.renameProject(editorDialog.projectId, value)
    closeEditorDialog()
    return
  }

  workspace.renameSession(editorDialog.sessionId, value)
  closeEditorDialog()
}

function openContextMenu(event, payload) {
  const safeX = Math.min(event.clientX, window.innerWidth - 212)
  const safeY = Math.min(event.clientY, window.innerHeight - 120)

  contextMenu.value = {
    x: Math.max(12, safeX),
    y: Math.max(12, safeY),
    ...payload
  }
}

function closeContextMenu() {
  contextMenu.value = null
}

function resolveCurrentName() {
  if (!contextMenu.value) return ''

  if (contextMenu.value.type === 'project') {
    return projectTree.value.find(item => item.id === contextMenu.value.projectId)?.name || ''
  }

  return (
    projectTree.value
      .flatMap(project => project.sessions)
      .find(item => item.sessionId === contextMenu.value.sessionId)?.displayTitle || ''
  )
}

function currentSettingsSection() {
  const section = String(route.query.section || '').trim()
  return settingsLinks.some(item => item.section === section) ? section : 'settings'
}

function isMainNavActive(item) {
  return route.path === item.path
}

function isSettingsNavActive(item) {
  return route.path === '/settings' && currentSettingsSection() === item.section
}

async function openAgentDispatchCenter() {
  closeMobileNav()
  const task = activeRuntimeTask.value
  const sessionId = String(task?.sessionId || '').trim()
  if (sessionId && sessionId !== activeSessionId.value) {
    let project = projectTree.value.find(item => item.sessions.some(session => session.sessionId === sessionId))
    if (!project) {
      await workspace.refreshWorkspace().catch(() => null)
      project = projectTree.value.find(item => item.sessions.some(session => session.sessionId === sessionId))
    }
    if (!project) {
      setSyncStatus('The task corresponding session has not been loaded yet, Please synchronize the workspace and try again.', 'error')
      return
    }
    workspace.selectSession(project.id, sessionId)
    await taskRuntime.refreshActiveTasks(sessionId)
  }
  if (task?.taskId) taskRuntime.focusTask(task.taskId)
  await router.push('/agent-dispatch')
}

async function toggleMobileNav() {
  if (mobileNavOpen.value) {
    closeMobileNav()
    return
  }
  mobileNavOpen.value = true
  await nextTick()
  firstFocusableInSideNav()?.focus()
}

function closeMobileNav(restoreFocus = true) {
  const wasOpen = mobileNavOpen.value
  mobileNavOpen.value = false
  if (wasOpen && restoreFocus) nextTick(() => mobileMenuButtonRef.value?.focus())
}

function focusableItemsInSideNav() {
  if (!sideNavRef.value) return []
  return [...sideNavRef.value.querySelectorAll('a[href], button:not(:disabled), [tabindex]:not([tabindex="-1"])')]
    .filter(element => !element.hasAttribute('hidden') && element.getAttribute('aria-hidden') !== 'true')
}

function firstFocusableInSideNav() {
  return focusableItemsInSideNav()[0] || null
}

function handleSidebarToggle() {
  if (window.innerWidth <= 1024) {
    closeMobileNav()
    return
  }
  collapseSidebar()
}

function handleSideNavClick(event) {
  if (window.innerWidth > 1024) return
  const target = event.target instanceof Element ? event.target : null
  if (target?.closest('a') || target?.closest('.new-session')) closeMobileNav(false)
}

function handleViewportChange() {
  isMobileViewport.value = window.innerWidth <= 1024
  if (!isMobileViewport.value) closeMobileNav(false)
}

function clampSidebarWidth(value) {
  const numeric = Number(value)
  if (!Number.isFinite(numeric)) return SIDEBAR_MIN_WIDTH
  return Math.min(SIDEBAR_MAX_WIDTH, Math.max(SIDEBAR_MIN_WIDTH, numeric))
}

function loadSidebarLayout() {
  try {
    const raw = localStorage.getItem(sidebarLayoutKey())
    if (!raw) return

    const parsed = JSON.parse(raw)
    sidebarWidth.value = clampSidebarWidth(parsed?.width)
    sidebarCollapsed.value = Boolean(parsed?.collapsed)
  } catch {
    sidebarWidth.value = SIDEBAR_MIN_WIDTH
    sidebarCollapsed.value = false
  }
}

function persistSidebarLayout() {
  localStorage.setItem(
    sidebarLayoutKey(),
    JSON.stringify({
      width: sidebarWidth.value,
      collapsed: sidebarCollapsed.value
    })
  )
}

function sidebarLayoutKey() {
  const userId = String(workspace.state.currentUserId || '').trim() || 'anonymous'
  return `${SIDEBAR_LAYOUT_KEY_PREFIX}:${userId}`
}

function expandSidebar() {
  sidebarCollapsed.value = false
  sidebarWidth.value = clampSidebarWidth(sidebarWidth.value)
  persistSidebarLayout()
}

function collapseSidebar() {
  sidebarCollapsed.value = true
  persistSidebarLayout()
}

function startSidebarResize(event) {
  if (window.innerWidth <= 1024) return

  closeContextMenu()
  sidebarCollapsed.value = false
  sidebarDragging.value = true

  const startX = event.clientX
  const startWidth = sidebarWidth.value

  const handlePointerMove = moveEvent => {
    sidebarWidth.value = clampSidebarWidth(startWidth + (moveEvent.clientX - startX))
  }

  const handlePointerUp = () => {
    sidebarDragging.value = false
    persistSidebarLayout()
    window.removeEventListener('pointermove', handlePointerMove)
    window.removeEventListener('pointerup', handlePointerUp)
    stopSidebarDrag = null
  }

  stopSidebarDrag = handlePointerUp
  window.addEventListener('pointermove', handlePointerMove)
  window.addEventListener('pointerup', handlePointerUp)
}

function handleGlobalPointer(event) {
  const target = event.target instanceof Element ? event.target : null
  if (notificationsOpen.value && !target?.closest('.notice-menu')) {
    notificationsOpen.value = false
  }
  if (!contextMenu.value) return
  if (target?.closest('.sidebar-context-menu')) return

  closeContextMenu()
}

function handleGlobalKeydown(event) {
  if (event.key === 'Tab' && mobileNavOpen.value && isMobileViewport.value) {
    const focusable = focusableItemsInSideNav()
    if (!focusable.length) return
    const first = focusable[0]
    const last = focusable[focusable.length - 1]
    const active = document.activeElement
    if (event.shiftKey && (active === first || !sideNavRef.value?.contains(active))) {
      event.preventDefault()
      last.focus()
    } else if (!event.shiftKey && (active === last || !sideNavRef.value?.contains(active))) {
      event.preventDefault()
      first.focus()
    }
    return
  }
  if (event.key !== 'Escape') return
  if (deleteDialog.open) {
    closeDeleteDialog()
    return
  }
  if (mobileNavOpen.value) {
    closeMobileNav()
    return
  }
  notificationsOpen.value = false
  closeContextMenu()
  if (editorDialog.open) closeEditorDialog()
}

watch(mobileNavOpen, value => {
  document.body.classList.toggle('mobile-nav-lock', value)
})

watch(autoSyncEnabled, () => {
  configureAutoSync()
})

watch(showNotifications, visible => {
  if (!visible) notificationsOpen.value = false
})

watch(activeRuntimeTask, task => {
  if (task?.taskId) {
    taskRuntime.retainTask(task.taskId)
    announcedTaskId.value = task.taskId
  }
})

watch(activeSessionId, sessionId => {
  if (sessionId && taskRuntime.state.initialized) taskRuntime.refreshActiveTasks(sessionId)
})

watch(() => route.fullPath, () => {
  closeMobileNav(false)
})

onMounted(async () => {
  await workspace.initialize()
  loadSidebarLayout()
  await taskRuntime.initialize({ sessionId: workspace.state.activeSessionId })
  await preferences.initialize(workspace.state.currentUserId)
  configureAutoSync()
  if (showNotifications.value) loadNotifications()
  window.addEventListener('pointerdown', handleGlobalPointer)
  window.addEventListener('keydown', handleGlobalKeydown)
  window.addEventListener('resize', handleViewportChange)
  window.addEventListener('focus', handleWindowFocus)
})

onBeforeUnmount(() => {
  window.removeEventListener('pointerdown', handleGlobalPointer)
  window.removeEventListener('keydown', handleGlobalKeydown)
  window.removeEventListener('resize', handleViewportChange)
  window.removeEventListener('focus', handleWindowFocus)
  document.body.classList.remove('mobile-nav-lock')
  stopSidebarDrag?.()
  if (syncStatusTimer) window.clearTimeout(syncStatusTimer)
  if (autoSyncTimer) window.clearInterval(autoSyncTimer)
  taskRuntime.dispose()
})
</script>

<style scoped>
.shell-task-status-announcement {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

.task-runtime-indicator {
  min-height: 36px;
  max-width: 220px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 0 10px;
  border: 1px solid var(--outline-variant);
  border-radius: 6px;
  background: var(--surface-container-low);
  color: var(--on-surface-variant);
  font: inherit;
  font-size: 12px;
  font-weight: 800;
  white-space: nowrap;
  cursor: pointer;
  animation: runtime-indicator-in 240ms ease-out;
  transition: transform 240ms cubic-bezier(0.25, 1, 0.5, 1), opacity 240ms cubic-bezier(0.25, 1, 0.5, 1);
}

.task-runtime-indicator:hover { transform: translateY(-1px); }
.task-runtime-indicator:focus-visible { outline: 3px solid var(--secondary); outline-offset: 2px; }
.task-runtime-indicator.running { border-color: rgba(0, 40, 142, .28); color: var(--primary); }
.task-runtime-indicator.reconnecting,
.task-runtime-indicator.cancelling { border-color: rgba(138, 89, 0, .34); color: var(--warning); }
.task-runtime-indicator .material-symbols-outlined { flex: 0 0 auto; font-size: 18px; }
.task-runtime-label { min-width: 0; overflow: hidden; text-overflow: ellipsis; }

@keyframes runtime-indicator-in {
  from { opacity: .65; transform: translateY(-2px); }
}

@media (max-width: 720px) {
  .task-runtime-indicator { max-width: 154px; overflow: hidden; text-overflow: ellipsis; }
}

@media (max-width: 390px) {
  .top-nav { gap: 2px; padding: 0 4px; }
  .mobile-menu { width: 40px; height: 40px; flex: 0 0 40px; }
  .top-title { flex: 0 1 auto; min-width: 0; overflow: hidden; }
  .top-title-name { font-size: 22px; line-height: 30px; white-space: nowrap; }
  .top-actions { min-width: 0; max-width: calc(100% - 44px); flex: 1 1 auto; justify-content: flex-end; gap: 2px; }
  .notice-menu { flex: 0 0 40px; }
  .top-actions .icon-button { width: 40px; height: 40px; flex: 0 0 40px; }
  .top-actions.has-runtime-task .dispatch-icon-button { display: none; }
  .task-runtime-indicator { min-width: 0; max-width: 104px; flex: 0 1 104px; height: 36px; padding: 0 6px; gap: 4px; overflow: hidden; }
  .task-runtime-indicator .material-symbols-outlined { font-size: 16px; }
}

@media (prefers-reduced-motion: reduce) {
  .task-runtime-indicator { animation: none; transition: none; }
}
</style>
