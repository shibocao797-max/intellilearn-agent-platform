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
      :inert="anyDialogOpen || (isMobileViewport && !mobileNavOpen)"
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
          :aria-label="$t('Collapse left column')"
          :title="$t('Collapse left column')"
          @click="handleSidebarToggle"
        >
          <span class="material-symbols-outlined">chevron_left</span>
        </button>
      </div>

      <button class="new-session" type="button" @click="handleCreateSession">
        <span class="material-symbols-outlined">add</span>
        {{ $t('New session') }}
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
          <span>{{ $t('Projects') }}</span>
          <button ref="createProjectButtonRef" class="mini-icon-button" type="button" :title="$t('New project')" :aria-label="$t('New project')" @click="openCreateProjectDialog">
            <span class="material-symbols-outlined">add</span>
          </button>
        </div>

        <div v-if="!projectTree.length" class="project-empty">
          <strong>{{ $t('No projects yet') }}</strong>
          <p>{{ $t('Your saved sessions will appear here.') }}</p>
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
                :title="$t('New session in {0}', [project.name])"
                :aria-label="$t('New session in {0}', [project.name])"
                @pointerdown.stop
                @click.stop="createSessionInProject(project.id)"
              >
                <span class="material-symbols-outlined">add</span>
              </button>
              <button
                type="button"
                class="project-action-button row-more-button"
                :aria-label="$t('Actions for project {0}', [project.name])"
                :title="$t('Actions for project {0}', [project.name])"
                aria-haspopup="menu"
                :aria-expanded="contextMenu?.type === 'project' && contextMenu.projectId === project.id"
                aria-controls="workspace-actions-menu"
                @click.stop="openContextMenu($event, { type: 'project', projectId: project.id })"
              >
                <span class="material-symbols-outlined" aria-hidden="true">more_horiz</span>
              </button>
            </div>

            <div v-if="!project.collapsed" class="session-list">
              <div
                v-for="session in project.sessions"
                :key="session.sessionId"
                class="session-item"
              >
              <button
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
                <small>{{ session.lastActiveLabel || $t('Just created') }}</small>
              </button>
              <button
                type="button"
                class="project-action-button row-more-button"
                :aria-label="$t('Actions for session {0}', [session.displayTitle])"
                :title="$t('Actions for session {0}', [session.displayTitle])"
                aria-haspopup="menu"
                :aria-expanded="contextMenu?.type === 'session' && contextMenu.sessionId === session.sessionId"
                aria-controls="workspace-actions-menu"
                @click.stop="openContextMenu($event, { type: 'session', projectId: project.id, sessionId: session.sessionId })"
              >
                <span class="material-symbols-outlined" aria-hidden="true">more_horiz</span>
              </button>
              </div>
            </div>
          </article>
        </div>
      </section>

      <div v-if="workspace.state.syncStatus === 'conflict'" class="workspace-save-warning" role="status" aria-live="polite">
        <span class="material-symbols-outlined" aria-hidden="true">sync_problem</span>
        <div>
          <strong>{{ $t('Workspace needs review') }}</strong>
          <p>{{ $t('Another device or an older draft changed this workspace. Automatic saving is paused.') }}</p>
          <p>{{ workspace.state.localCacheAvailable ? $t('Local changes are kept on this device.') : $t('Keep this page open to preserve your changes.') }}</p>
          <button ref="workspaceReviewButtonRef" type="button" class="workspace-retry-button" @click="openWorkspaceConflictDialog">
            <span class="material-symbols-outlined" aria-hidden="true">compare_arrows</span>
            {{ $t('Review workspace changes') }}
          </button>
        </div>
      </div>
      <div v-else-if="workspace.state.syncStatus === 'error'" class="workspace-save-warning" role="status" aria-live="polite">
        <span class="material-symbols-outlined" aria-hidden="true">cloud_off</span>
        <div>
          <strong>{{ $t('Workspace not synced') }}</strong>
          <p>{{ workspace.state.localCacheAvailable ? $t('Local changes are kept on this device.') : $t('Keep this page open to preserve your changes.') }}</p>
          <button type="button" class="workspace-retry-button" :disabled="syncing" @click="syncWorkspace">
            <span class="material-symbols-outlined" aria-hidden="true">refresh</span>
            {{ syncing ? $t('Retrying...') : $t('Retry sync') }}
          </button>
        </div>
      </div>
      <p v-else-if="workspace.state.syncStatus === 'saving'" class="workspace-save-status" role="status" aria-live="polite">{{ $t('Saving workspace...') }}</p>
      <button v-if="workspace.state.recoveryAvailable" type="button" class="workspace-retry-button workspace-recovery-button" @click="openWorkspaceRecovery">
        <span class="material-symbols-outlined" aria-hidden="true">history</span>
        {{ $t('Review recovery copy') }}
      </button>

      <nav class="nav-section nav-footer">
        <div class="settings-dock" :class="{ active: isSettingsRoute }">
          <RouterLink
            class="nav-link settings-trigger"
            :class="{ active: isSettingsRoute }"
            :to="{ name: 'settings', query: { section: 'settings' } }"
          >
            <span class="material-symbols-outlined" :class="{ filled: isSettingsRoute }">settings</span>
            <span>{{ $t('Settings') }}</span>
          </RouterLink>

          <div class="settings-flyout" role="menu" :aria-label="$t('Settings submenu')">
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
      :aria-label="$t('Close navigation menu')"
      :inert="anyDialogOpen"
      @click="closeMobileNav"
    ></button>

    <button
      v-if="sidebarCollapsed"
      class="edge-restore-button edge-restore-left"
      type="button"
      :aria-label="$t('Expand the left column')"
      :title="$t('Expand the left column')"
      :inert="anyDialogOpen"
      @click="expandSidebar"
    >
      <span class="material-symbols-outlined">chevron_right</span>
    </button>

    <div
      v-if="!sidebarCollapsed"
      class="layout-resize-handle sidebar-resize-handle"
      role="separator"
      aria-orientation="vertical"
      :aria-label="$t('Adjust left column width')"
      :inert="anyDialogOpen"
      @pointerdown.prevent.stop="startSidebarResize"
    ></div>

    <div class="workspace" :inert="anyDialogOpen">
      <header class="top-nav">
        <button
          ref="mobileMenuButtonRef"
          class="mobile-menu"
          type="button"
          :aria-label="mobileNavOpen ?$t('Close navigation menu') : $t('Open navigation menu')"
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
              :title="$t('Notifications')"
              :aria-label="$t('Notifications')"
              :aria-expanded="notificationsOpen"
              @click="toggleNotifications"
            >
              <span class="material-symbols-outlined">notifications_active</span>
              <span v-if="unreadNotificationCount" class="notice-badge">{{ unreadNotificationCount > 99 ?'99+' : unreadNotificationCount }}</span>
            </button>
            <section v-if="notificationsOpen" class="notice-popover" :aria-label="$t('Recent notifications')">
              <header class="notice-popover-head">
                <div><strong>{{ $t('Recent notifications') }}</strong><small>{{ unreadNotificationCount ?$t('{0} unread items', [unreadNotificationCount]) : $t('All read') }}</small></div>
                <button type="button" class="notice-mark-all" :disabled="!unreadNotificationCount || markingAllNotifications" @click="markAllNotificationsRead">
                  {{ markingAllNotifications ?$t('Marking.') : $t('Mark all as read') }}
                </button>
              </header>
              <div v-if="notificationsLoading" class="notice-state">{{ $t('Loading notifications.') }}</div>
              <div v-else-if="notificationError" class="notice-state error">{{ notificationError }}</div>
              <div v-else-if="!notifications.length" class="notice-state">{{ $t('No notifications') }}</div>
              <div v-else class="notice-list">
                <article v-for="notice in notifications" :key="notice.noticeId" class="notice-item" :class="{ unread: !notice.isRead }">
                  <button type="button" class="notice-content" :disabled="notice.isRead || noticeMarkingId === notice.noticeId" @click="markNotificationRead(notice)">
                    <span class="notice-title-row"><strong>{{ notice.noticeTitle }}</strong><i v-if="!notice.isRead"></i></span>
                    <span>{{ notice.noticeType === '2' ?$t('Announcement') : $t('Notifications') }}</span>
                    <small>{{ formatNoticeTime(notice.createTime) }}</small>
                  </button>
                  <div class="notice-actions">
                    <button v-if="!notice.isRead" type="button" class="notice-read-button" :disabled="noticeMarkingId === notice.noticeId" @click="markNotificationRead(notice)">
                      {{ noticeMarkingId === notice.noticeId ?$t('Processing') : $t('Mark as read') }}
                    </button>
                    <button
                      type="button"
                      class="notice-delete-button"
                      :disabled="noticeDeletingId === notice.noticeId"
                      :title="noticeDeletingId === notice.noticeId ?$t('Deleting') : $t('Remove from my notifications')"
                      :aria-label="noticeDeletingId === notice.noticeId ?$t(&quot;Deleting notification&quot;) : $t('Remove from my notifications: {0}', [notice.noticeTitle])"
                      @click="hideNotification(notice)"
                    >
                      <span class="material-symbols-outlined">delete</span>
                    </button>
                  </div>
                </article>
              </div>
            </section>
          </div>
          <button v-if="workspace.state.syncStatus === 'conflict'" class="icon-button workspace-conflict-trigger" type="button" :title="$t('Review workspace changes')" :aria-label="$t('Review workspace changes')" @click="openWorkspaceConflictDialog">
            <span class="material-symbols-outlined" aria-hidden="true">sync_problem</span>
          </button>
          <button class="icon-button sync-button" type="button" :disabled="syncing" :title="syncing ?$t('Synchronizing') : $t('Synchronize workspace')" :aria-label="syncing ?$t('Synchronizing') : $t('Synchronize workspace')" @click="syncWorkspace">
            <span class="material-symbols-outlined" :class="{ spin: syncing }">sync</span>
          </button>
          <button v-if="showAgentDispatch && route.name !== 'agentDispatch'" class="icon-button dispatch-icon-button" type="button" :title="$t('Open agent workspace')" :aria-label="$t('Open agent workspace')" @click="openAgentDispatchCenter">
            <span class="material-symbols-outlined">account_tree</span>
          </button>
          <button v-if="showAgentDispatch && route.name !== 'agentDispatch'" class="agent-dispatch" type="button" @click="openAgentDispatchCenter">
            <span class="material-symbols-outlined filled">account_tree</span>
            {{ $t('Agent workspace') }}
          </button>
          <span v-if="syncStatus" class="sync-status" :class="syncStatusTone" role="status" aria-live="polite">{{ syncStatus }}</span>
        </div>
      </header>

      <p
        v-if="workspace.state.recoveryAvailable && !workspace.state.recoveryDurable"
        class="workspace-save-status workspace-recovery-warning"
        role="status"
        aria-live="polite"
        aria-atomic="true"
      >
        {{ $t('Browser storage is unavailable. Keep this page open; a recovery copy cannot survive closing it.') }}
      </p>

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
      id="workspace-actions-menu"
      ref="contextMenuRef"
      class="sidebar-context-menu"
      role="menu"
      :aria-label="contextMenu.type === 'project' ? $t('Project actions') : $t('Session actions')"
      :style="{ left: `${contextMenu.x}px`, top: `${contextMenu.y}px` }"
      @click.stop
      @keydown.stop="handleContextMenuKeydown"
    >
      <button type="button" role="menuitem" tabindex="-1" @click="openRenameDialogFromMenu">
        <span class="material-symbols-outlined">edit</span>
        <span>{{ contextMenu.type === 'project' ?$t('Rename project') : $t('Rename session') }}</span>
      </button>
      <button type="button" role="menuitem" tabindex="-1" class="danger" @click="deleteFromMenu">
        <span class="material-symbols-outlined">delete</span>
        <span>{{ contextMenu.type === 'project' ?$t('Delete project') : $t('Delete session') }}</span>
      </button>
    </div>

    <div v-if="editorDialog.open" class="dialog-scrim" @click.self="closeEditorDialog">
      <form ref="editorDialogRef" class="dialog-card" role="dialog" aria-modal="true" aria-labelledby="editor-dialog-title" tabindex="-1" @submit.prevent="submitEditorDialog" @keydown.stop="handleDialogKeydown($event, 'editor')">
        <header>
          <h3 id="editor-dialog-title">{{ dialogTitle }}</h3>
          <button class="icon-button" type="button" :aria-label="$t('Close name editor')" :title="$t('Close name editor')" @click="closeEditorDialog">
            <span class="material-symbols-outlined">close</span>
          </button>
        </header>

        <label class="field">
          <span>{{ editorDialog.mode === 'rename-session' ?$t('session name') : $t('Project name') }}</span>
          <input
            ref="editorInputRef"
            v-model.trim="editorDialog.value"
            class="control"
            required
            :aria-invalid="Boolean(editorDialog.error)"
            :aria-describedby="editorDialog.error ? 'editor-dialog-error' : undefined"
            :placeholder="editorDialog.mode === 'create-project' ?$t('e.g.: AI+Learn') : $t('Enter new name')"
          />
        </label>
        <p v-if="editorDialog.error" id="editor-dialog-error" class="dialog-error" role="alert">{{ editorDialog.error }}</p>

        <footer class="dialog-actions">
          <button class="ghost-button" type="button" @click="closeEditorDialog">{{ $t('Cancel') }}</button>
          <button class="primary-button dialog-submit" type="submit">{{ $t('Save') }}</button>
        </footer>
      </form>
    </div>

    <div v-if="deleteDialog.open" class="dialog-scrim delete-dialog-scrim" @click.self="closeDeleteDialog()">
      <section ref="deleteDialogRef" class="dialog-card delete-dialog" role="dialog" aria-modal="true" aria-labelledby="delete-dialog-title" aria-describedby="delete-dialog-description" tabindex="-1" @keydown.stop="handleDialogKeydown($event, 'delete')">
        <div class="delete-dialog-icon" aria-hidden="true">
          <span class="material-symbols-outlined">delete_forever</span>
        </div>
        <header>
          <h3 id="delete-dialog-title">{{ deleteDialogTitle }}</h3>
        </header>
        <p id="delete-dialog-description">{{ deleteDialogDescription }}</p>
        <p v-if="deleteDialog.error" class="delete-dialog-error" role="alert">{{ deleteDialog.error }}</p>
        <footer class="dialog-actions">
          <button ref="deleteCancelButtonRef" class="ghost-button" type="button" :disabled="deleteDialog.submitting" @click="closeDeleteDialog()">{{ $t('Cancel') }}</button>
          <button class="danger-button" type="button" :disabled="deleteDialog.submitting" @click="confirmDelete">
            {{ deleteDialog.submitting ?$t('Deleting') : $t("Confirm deletion") }}
          </button>
        </footer>
      </section>
    </div>
    <div v-if="workspaceConflictDialogOpen" class="dialog-scrim" @click.self="closeWorkspaceConflictDialog">
      <section ref="workspaceConflictDialogRef" class="dialog-card workspace-conflict-dialog" role="dialog" aria-modal="true" aria-labelledby="workspace-conflict-title" aria-describedby="workspace-conflict-description" tabindex="-1" @keydown.stop="handleDialogKeydown($event, 'workspace')">
        <header>
          <h3 id="workspace-conflict-title">{{ $t('Review workspace changes') }}</h3>
          <button ref="workspaceConflictCloseRef" class="icon-button" type="button" :disabled="workspace.state.conflict?.loading || workspaceResolutionBusy" :aria-label="$t('Close workspace review')" @click="closeWorkspaceConflictDialog">
            <span class="material-symbols-outlined" aria-hidden="true">close</span>
          </button>
        </header>
        <p id="workspace-conflict-description">{{ $t('Automatic saving is paused. Compare both versions before choosing. Your latest local edits are included.') }}</p>
        <p class="workspace-conflict-backup">{{ workspace.state.localCacheAvailable ? $t('Loading the remote version keeps a recovery copy on this device for this account.') : $t('Browser storage is unavailable. Keep this page open; a recovery copy cannot survive closing it.') }}</p>
        <div class="workspace-conflict-comparison">
          <section v-for="summary in workspaceConflictSummaries" :key="summary.key" :aria-label="summary.label">
            <h4>{{ summary.label }}</h4>
            <template v-if="summary.available">
              <p>{{ $t('{0} projects, {1} session references', [summary.projectCount, summary.referenceCount]) }}</p>
              <ul>
                <li v-for="(name, index) in summary.names" :key="index">{{ name }}</li>
              </ul>
              <p v-if="summary.remaining">{{ $t('And {0} more projects', [summary.remaining]) }}</p>
              <p>{{ $t('Assistant name: {0}', [summary.nickname]) }}</p>
            </template>
            <p v-else>{{ $t('Load the remote version to compare it safely.') }}</p>
          </section>
        </div>
        <p v-if="workspace.state.conflict?.loading || workspaceResolutionBusy" role="status" aria-live="polite">{{ $t('Checking or saving the workspace...') }}</p>
        <p v-if="workspace.state.conflict?.error" class="dialog-error" role="alert">{{ workspace.state.conflict.error }}</p>
        <footer class="dialog-actions workspace-conflict-actions">
          <button class="ghost-button" type="button" :disabled="workspace.state.conflict?.loading || workspaceResolutionBusy" @click="workspace.reviewWorkspaceConflict">{{ $t('Refresh comparison') }}</button>
          <button class="ghost-button" type="button" :disabled="!workspace.state.conflict?.remote || workspace.state.conflict?.loading || workspaceResolutionBusy" @click="resolveWorkspaceConflict('remote')">{{ $t('Load remote version') }}</button>
          <button class="primary-button" type="button" :disabled="!workspace.state.conflict?.remote || workspace.state.conflict?.loading || workspaceResolutionBusy" @click="resolveWorkspaceConflict('local')">{{ $t('Keep this device version') }}</button>
        </footer>
      </section>
    </div>
  </div>
</template>

<script setup>
import { t } from '@/locales'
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
  if (editorDialog.mode === 'create-project') return t("New project")
  if (editorDialog.mode === 'rename-project') return t("Rename project")
  return t("Rename session")
})
const deleteDialogTitle = computed(() => deleteDialog.type === 'project' ?t("Delete project") : t("Delete session"))
const deleteDialogDescription = computed(() => {
  if (deleteDialog.type === 'project') {
    return deleteDialog.sessionCount
      ? t("Delete project \"{0}\" and its {1} sessions? This cannot be undone.", [deleteDialog.targetName, deleteDialog.sessionCount])
      : t("Delete project \"{0}\"? This cannot be undone.", [deleteDialog.targetName])
  }
  return t("Delete session \"{0}\"? This cannot be undone.", [deleteDialog.targetName])
})
const shellStyle = computed(() => ({
  '--sidebar-runtime-width': `${sidebarCollapsed.value ? 0 : sidebarWidth.value}px`
}))

const contextMenu = ref(null)
const contextMenuRef = ref(null)
const editorDialogRef = ref(null)
const editorInputRef = ref(null)
const deleteDialogRef = ref(null)
const deleteCancelButtonRef = ref(null)
const workspaceReviewButtonRef = ref(null)
const workspaceConflictDialogRef = ref(null)
const workspaceConflictCloseRef = ref(null)
const workspaceConflictDialogOpen = ref(false)
const workspaceResolutionBusy = ref(false)
let workspaceConflictTrigger = null
const createProjectButtonRef = ref(null)
let editorDialogTrigger = null
let deleteDialogTrigger = null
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
  value: '',
  error: ''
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
const anyDialogOpen = computed(() => editorDialog.open || deleteDialog.open || workspaceConflictDialogOpen.value)
const workspaceConflictSummaries = computed(() => [
  summarizeWorkspace('local', t('This device'), workspace.state),
  summarizeWorkspace('remote', t('Remote version'), workspace.state.conflict?.remote)
])

function summarizeWorkspace(key, label, metadata) {
  const projects = metadata?.projects || []
  return { key, label, available: Boolean(metadata), projectCount: projects.length,
    referenceCount: projects.reduce((count, project) => count + project.sessionIds.length, 0),
    names: projects.slice(0, 3).map(project => project.name), remaining: Math.max(0, projects.length - 3),
    nickname: metadata?.coordinatorNickname || '' }
}

async function openWorkspaceConflictDialog() {
  workspaceConflictTrigger = document.activeElement
  closeContextMenu()
  notificationsOpen.value = false
  workspaceConflictDialogOpen.value = true
  nextTick(() => workspaceConflictDialogRef.value?.focus())
  await workspace.reviewWorkspaceConflict()
  if (workspaceConflictDialogOpen.value) nextTick(() => workspaceConflictCloseRef.value?.focus())
}

function closeWorkspaceConflictDialog() {
  if (workspace.state.conflict?.loading || workspaceResolutionBusy.value) return
  workspaceConflictDialogOpen.value = false
  nextTick(() => restoreOverlayFocus(workspaceConflictTrigger))
}

async function resolveWorkspaceConflict(choice) {
  if (workspaceResolutionBusy.value) return
  workspaceResolutionBusy.value = true
  let resolved = false
  try { resolved = choice === 'remote' ? await workspace.loadRemoteWorkspace() : await workspace.keepLocalWorkspace() }
  finally { workspaceResolutionBusy.value = false }
  if (resolved) closeWorkspaceConflictDialog()
}

async function openWorkspaceRecovery() {
  workspaceConflictTrigger = document.activeElement
  workspaceConflictDialogOpen.value = true
  nextTick(() => workspaceConflictDialogRef.value?.focus())
  await workspace.restoreWorkspaceRecovery()
  if (workspaceConflictDialogOpen.value) nextTick(() => workspaceConflictCloseRef.value?.focus())
}

const mainNav = [
  { path: '/chat', label: t("Chat"), icon: 'chat' },
  { path: '/agent-dispatch', label: t("Agent workspace"), icon: 'account_tree' },
  { path: '/profile', label: t("Profile"), icon: 'person' },
  { path: '/resources', label: t("Resources"), icon: 'article' },
  { path: '/quiz', label: t("Quiz"), icon: 'quiz' },
  { path: '/report', label: t("Report"), icon: 'analytics' }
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
      label: t("Reconnecting"),
      detail: t("The task is still executing on the server, Restoring status connection.")
    }
  }

  if (task._finalizationPending) {
    return {
      tone: 'running',
      icon: 'sync',
      label: t("Task ending synchronization in progress"),
      detail: t("Task {0} Completing the final state.", [String(task.taskId || '').slice(0, 8)])
    }
  }

  if (String(task.status).toUpperCase() === 'CANCELLING') {
    return {
      tone: 'cancelling',
      icon: 'pending_actions',
      label: t("Canceling task"),
      detail: t("Task {0} Waiting for cancellation receipt.", [task.taskId.slice(0, 8)])
    }
  }

  const runningCount = Object.values(task.progressByAgent || {})
    .filter(progress => ['RUNNING', 'GENERATING', 'PROCESSING', 'REVISING', 'IN_PROGRESS'].includes(String(progress?.status || '').toUpperCase()))
    .length
  return {
    tone: 'running',
    icon: 'progress_activity',
    label: runningCount ? t('Collaborating agents: {0}', [runningCount]) : t("Learning task is being executed"),
    detail: t("Task {0}, View task activity.", [String(task.taskId || '').slice(0, 8)])
  }
})
const taskStatusAnnouncement = computed(() => {
  const task = announcementTask.value
  if (!task) {
    if (taskRuntime.state.connectionStatus === 'connecting') return t("Connecting to task service.")
    return taskRuntime.state.connectionStatus === 'reconnecting' ?t("Task connection is being restored.") : ''
  }

  const taskLabel = String(task.taskId || '').slice(0, 8) || t("Current task")
  if (taskRuntime.state.connectionStatus === 'connecting') return t("Task {0} Connecting to task service.", [taskLabel])
  if (task.connectionStatus === 'reconnecting' || taskRuntime.state.connectionStatus === 'reconnecting') {
    return t("Task {0} Connection is recovering, The server task is still executing.", [taskLabel])
  }
  if (task._finalizationPending) return t("Task {0} Finished, Synchronizing final state.", [taskLabel])

  const statusLabels = {
    CREATED: t("Created"),
    ACCEPTED: t("Received"),
    PENDING: t("Waiting for execution"),
    QUEUED: t("Queuing"),
    RUNNING: t("Running"),
    PROCESSING: t("Processing"),
    IN_PROGRESS: t("Running"),
    CANCELLING: t("Canceling"),
    SUCCEEDED: t("Completed"),
    COMPLETED: t("Completed"),
    SUCCESS: t("Completed"),
    DONE: t("Completed"),
    FAILED: t("Failed"),
    ERROR: t("Failed"),
    CANCELLED: t("Canceled")
  }
  const status = String(task.status || '').toUpperCase()
  const phase = task.currentPhase ?t(", Current stage {0}", [task.currentPhase]) : ''
  const error = ['FAILED', 'ERROR'].includes(status) && task.error ?`, ${sanitizeDisplayText(task.error)}` : ''
  return t("Task {0}{1}{2}{3}.", [taskLabel, statusLabels[status] || t('Status updated'), phase, error])
})

const settingsLinks = [
  { section: 'user', label: t("My account"), icon: 'account_circle' },
  { section: 'menu', label: t("Menu"), icon: 'segment' },
  { section: 'settings', label: t("Preferences"), icon: 'settings' }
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
      noticeTitle: notice.noticeTitle || t("Unnamed notification"),
      noticeType: notice.noticeType || '',
      createTime: notice.createTime || '',
      isRead: Boolean(notice.isRead)
    }))
    const serverUnread = Number(response?.unreadCount)
    unreadNotificationCount.value = Number.isFinite(serverUnread)
      ? Math.max(0, serverUnread)
      : notifications.value.filter(notice => !notice.isRead).length
  } catch (error) {
    notificationError.value = error?.message || t("Notification loading failed, Please try again later.")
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
    notificationError.value = error?.message || t("Mark read failed, Please retry.")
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
    notificationError.value = error?.message || t("Mark all as read failed, Please retry.")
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
    notificationError.value = error?.message || t("Failed to delete notification, Please retry.")
  } finally {
    noticeDeletingId.value = null
  }
}

function formatNoticeTime(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return date.toLocaleString('zh-CN', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false })
}

async function syncWorkspace({ silent = false } = {}) {
  if (syncing.value) return
  if (workspace.state.conflict) {
    if (!silent) await openWorkspaceConflictDialog()
    return
  }
  syncing.value = true
  if (!silent) syncStatus.value = ''
  try {
    const synchronized = await workspace.refreshWorkspace()
    if (!silent) {
      if (synchronized) setSyncStatus(t("Workspace and sessions are synced"), 'success')
      else setSyncStatus(t("The workspace changed while syncing. Retry synchronization."), 'error')
    }
  } catch (error) {
    if (!silent) setSyncStatus(error?.message || t("Synchronization failed, Please try again later."), 'error')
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
  try {
    await workspace.createSessionInActiveProject()
    closeContextMenu()
    closeMobileNav()
    router.push('/chat')
  } catch (error) {
    setSyncStatus(error?.message || t("The session could not be created. Try again."), 'error')
  }
}

async function createSessionInProject(projectId) {
  workspace.selectProject(projectId)
  await handleCreateSession()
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
  editorDialogTrigger = document.activeElement
  closeContextMenu()
  editorDialog.open = true
  editorDialog.mode = 'create-project'
  editorDialog.projectId = ''
  editorDialog.sessionId = ''
  editorDialog.value = ''
  editorDialog.error = ''
  nextTick(() => editorInputRef.value?.focus())
}

function openRenameDialogFromMenu() {
  if (!contextMenu.value) return

  editorDialogTrigger = contextMenu.value.trigger
  editorDialog.open = true
  editorDialog.mode = contextMenu.value.type === 'project' ?'rename-project' : 'rename-session'
  editorDialog.projectId = contextMenu.value.projectId || ''
  editorDialog.sessionId = contextMenu.value.sessionId || ''
  editorDialog.value = resolveCurrentName()
  editorDialog.error = ''
  closeContextMenu()
  nextTick(() => {
    editorInputRef.value?.focus()
    editorInputRef.value?.select()
  })
}

function deleteFromMenu() {
  if (!contextMenu.value) return

  if (contextMenu.value.type === 'project') {
    const targetProject = projectTree.value.find(item => item.id === contextMenu.value.projectId)
    openDeleteDialog({
      type: 'project',
      projectId: contextMenu.value.projectId,
      targetName: targetProject?.name || t("Unnamed project"),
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
    targetName: session?.displayTitle || t("Current session")
  })
}

function openDeleteDialog(payload) {
  deleteDialogTrigger = contextMenu.value?.trigger || document.activeElement
  deleteDialog.open = true
  deleteDialog.type = payload.type
  deleteDialog.projectId = payload.projectId || ''
  deleteDialog.sessionId = payload.sessionId || ''
  deleteDialog.targetName = payload.targetName || ''
  deleteDialog.sessionCount = payload.sessionCount || 0
  deleteDialog.submitting = false
  deleteDialog.error = ''
  closeContextMenu()
  nextTick(() => deleteCancelButtonRef.value?.focus())
}

function closeDeleteDialog(force = false) {
  if (!deleteDialog.open) return
  if (deleteDialog.submitting && !force) return
  deleteDialog.open = false
  deleteDialog.type = ''
  deleteDialog.projectId = ''
  deleteDialog.sessionId = ''
  deleteDialog.targetName = ''
  deleteDialog.sessionCount = 0
  deleteDialog.error = ''
  const trigger = deleteDialogTrigger
  deleteDialogTrigger = null
  nextTick(() => restoreOverlayFocus(trigger))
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
    deleteDialog.error = error?.message || (deleteDialog.type === 'project' ?t("Could not delete project, Please try again later.") : t("Failed to delete session, Please try again later."))
  } finally {
    deleteDialog.submitting = false
  }
}

function closeEditorDialog() {
  if (!editorDialog.open) return
  editorDialog.open = false
  editorDialog.projectId = ''
  editorDialog.sessionId = ''
  editorDialog.value = ''
  editorDialog.error = ''
  const trigger = editorDialogTrigger
  editorDialogTrigger = null
  nextTick(() => restoreOverlayFocus(trigger))
}

function submitEditorDialog() {
  const value = editorDialog.value.trim()
  if (!value) {
    editorDialog.error = t("Enter a name before saving.")
    editorInputRef.value?.focus()
    return
  }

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
  const source = event.currentTarget
  const trigger = source?.matches('button') ? source : source?.querySelector('button') || source
  if (event.type === 'click' && contextMenu.value?.trigger === trigger) {
    closeContextMenu(true)
    return
  }
  const bounds = source?.getBoundingClientRect()
  const anchored = event.type === 'click' || (event.clientX === 0 && event.clientY === 0)
  const safeX = Math.min(anchored ? bounds?.right - 200 : event.clientX, window.innerWidth - 212)
  const safeY = Math.min(anchored ? bounds?.bottom + 4 : event.clientY, window.innerHeight - 120)

  contextMenu.value = {
    x: Math.max(12, safeX),
    y: Math.max(12, safeY),
    trigger,
    ...payload
  }
  nextTick(() => contextMenuRef.value?.querySelector('[role="menuitem"]')?.focus())
}

function closeContextMenu(restoreFocus = false) {
  const trigger = contextMenu.value?.trigger
  contextMenu.value = null
  if (restoreFocus) nextTick(() => restoreOverlayFocus(trigger))
}

function restoreOverlayFocus(trigger) {
  if (trigger?.isConnected && !trigger.closest('[inert]')) trigger.focus()
  else if (isMobileViewport.value && !mobileNavOpen.value) mobileMenuButtonRef.value?.focus()
  else createProjectButtonRef.value?.focus()
}

function handleContextMenuKeydown(event) {
  if (event.isComposing || event.keyCode === 229) return
  const items = [...(contextMenuRef.value?.querySelectorAll('[role="menuitem"]') || [])]
  if (event.key === 'Escape' || event.key === 'Tab') {
    event.preventDefault()
    closeContextMenu(true)
    return
  }
  if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key) || !items.length) return
  event.preventDefault()
  const index = items.indexOf(document.activeElement)
  const nextIndex = event.key === 'Home' ? 0 : event.key === 'End' ? items.length - 1
    : (index + (event.key === 'ArrowUp' ? -1 : 1) + items.length) % items.length
  items[nextIndex]?.focus()
}

function handleDialogKeydown(event, kind) {
  if (event.isComposing || event.keyCode === 229) return
  if (event.key === 'Escape') {
    event.preventDefault()
    if (kind === 'editor') closeEditorDialog()
    else if (kind === 'workspace') closeWorkspaceConflictDialog()
    else closeDeleteDialog()
    return
  }
  if (event.key !== 'Tab') return
  const dialog = kind === 'editor' ? editorDialogRef.value : kind === 'workspace' ? workspaceConflictDialogRef.value : deleteDialogRef.value
  const items = [...(dialog?.querySelectorAll('button:not(:disabled), input:not(:disabled), [tabindex]:not([tabindex="-1"])') || [])]
  if (!items.length) {
    event.preventDefault()
    dialog?.focus()
    return
  }
  const first = items[0]
  const last = items[items.length - 1]
  if (event.shiftKey && (document.activeElement === first || !dialog?.contains(document.activeElement))) {
    event.preventDefault()
    last.focus()
  } else if (!event.shiftKey && (document.activeElement === last || !dialog?.contains(document.activeElement))) {
    event.preventDefault()
    first.focus()
  }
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
      setSyncStatus(t("The task corresponding session has not been loaded yet, Please synchronize the workspace and try again."), 'error')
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
  if (target && contextMenu.value.trigger?.contains(target)) return

  closeContextMenu()
}

function handleGlobalKeydown(event) {
  if (event.isComposing || event.keyCode === 229) return
  if (contextMenu.value || anyDialogOpen.value) return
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

watch(() => workspace.state.currentUserId, () => {
  workspaceConflictDialogOpen.value = false
  workspaceResolutionBusy.value = false
  workspaceConflictTrigger = null
}, { flush: 'sync' })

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
  closeContextMenu()
  closeEditorDialog()
  closeDeleteDialog()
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
.project-row { gap: 2px; }
.project-main-button { padding-left: 4px; padding-right: 4px; }
.row-more-button { width: 36px; height: 36px; border-radius: 6px; color: var(--on-surface-variant); }
.session-item { display: flex; align-items: center; gap: 2px; min-width: 0; }
.session-item .session-row { flex: 1 1 auto; min-width: 0; width: auto; border-radius: 6px; }
.session-item .row-more-button { flex: 0 0 36px; }
.sidebar-context-menu { width: 200px; max-width: calc(100vw - 24px); border-radius: 6px; }
.sidebar-context-menu button { min-height: 44px; }
.dialog-card { border-radius: 8px; max-height: calc(100dvh - 48px); overflow-y: auto; }
.dialog-error { margin: 0; color: var(--error); font-size: 13px; line-height: 20px; }
.workspace-save-warning { display: flex; align-items: flex-start; gap: 8px; margin: 8px 12px; padding: 12px; border-left: 3px solid var(--warning); background: var(--surface-container); font-size: 12px; line-height: 18px; }
.workspace-save-warning > .material-symbols-outlined { flex: 0 0 auto; font-size: 20px; color: var(--warning); }
.workspace-save-warning strong { font-size: 12px; }
.workspace-save-warning p { margin: 4px 0; color: var(--on-surface-variant); }
.workspace-retry-button { display: inline-flex; align-items: center; gap: 4px; min-height: 36px; padding: 0 4px; border: 0; background: transparent; color: var(--primary); font: inherit; font-weight: 600; }
.workspace-retry-button .material-symbols-outlined { font-size: 18px; }
.workspace-save-status { margin: 4px 18px 10px; color: var(--on-surface-variant); font-size: 12px; line-height: 18px; }
.workspace-recovery-button { margin: 0 14px 8px; }
.workspace-conflict-trigger { color: var(--warning); }
.workspace-conflict-dialog { width: min(640px, calc(100vw - 32px)); min-width: 0; }
.workspace-conflict-dialog > p { margin: 0; line-height: 1.6; overflow-wrap: anywhere; }
.workspace-conflict-backup { color: var(--on-surface-variant); font-size: 13px; }
.workspace-conflict-comparison { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px; }
.workspace-conflict-comparison > section { min-width: 0; padding-top: 12px; border-top: 1px solid var(--outline-variant); }
.workspace-conflict-comparison h4 { margin: 0 0 8px; font-size: 14px; }
.workspace-conflict-comparison p, .workspace-conflict-comparison li { margin: 6px 0; font-size: 13px; line-height: 1.6; overflow-wrap: anywhere; }
.workspace-conflict-comparison ul { margin: 8px 0; padding-left: 20px; }
.workspace-conflict-actions { flex-wrap: wrap; }
.workspace-conflict-actions button { min-height: 44px; white-space: normal; }
@media (max-width: 540px) {
  .workspace-conflict-comparison { grid-template-columns: minmax(0, 1fr); gap: 12px; }
  .workspace-conflict-actions { display: grid; grid-template-columns: minmax(0, 1fr); }
}
.row-more-button:focus-visible, .workspace-retry-button:focus-visible, .sidebar-context-menu button:focus-visible { outline: 2px solid var(--secondary); outline-offset: 2px; }
@media (max-width: 1024px) {
  .project-action-button { width: 44px; height: 44px; border-radius: 6px; }
  .session-item .row-more-button { flex-basis: 44px; }
  .workspace-retry-button { min-height: 44px; }
}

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
