import { t } from '@/locales'
import { computed, reactive, readonly } from 'vue'
import { authApi, eduApi } from '@/services/api'
import { WorkspaceApiError } from '@/services/http'
import { getAuthProfile, getToken, setAuthProfile } from '@/services/storage'

const STORAGE_KEY_PREFIX = 'eduai-workspace-v2'
// Preserve the historical stored identity; localization belongs to the display projection.
const DEFAULT_PROJECT_NAME = 'Default project'
const UNTITLED_PROJECT_NAME = t("Unnamed project")
const NEW_SESSION_NAME = t("New session")
const DEFAULT_COORDINATOR_NICKNAME = t("Coordinating agents")
const MAX_COORDINATOR_NICKNAME_LENGTH = 20
const CONTROL_CHARACTER_PATTERN = /[\u0000-\u001f\u007f-\u009f]/
const REVISION_PATTERN = /^v1:(?:empty|[0-9a-f]{64})$/

const state = reactive({
  initialized: false,
  initializing: null,
  currentUserId: '',
  sessions: [],
  projects: [],
  sessionNames: {},
  coordinatorNickname: DEFAULT_COORDINATOR_NICKNAME,
  activeProjectId: '',
  activeSessionId: '',
  sessionSelectionVersion: 0,
  syncStatus: 'idle',
  syncError: '',
  localCacheAvailable: true,
  conflict: null,
  recoveryAvailable: false,
  recoveryDurable: true
})

let workspaceSaveQueue = Promise.resolve()
let workspaceMutationVersion = 0
let workspaceSyncedVersion = 0
let workspaceContextVersion = 0
let workspaceToken = ''
let workspaceRemoteReady = false
let workspaceRevision = ''
let workspaceBaseRevision = null
let workspaceReviewRequired = false
let workspaceResolutionVersion = 0
let workspaceRecovery = null
let workspaceDraftOrigin = 'local'

const projectTree = computed(() => {
  const sessionMap = new Map(
    state.sessions.map(session => [
      session.sessionId,
      {
        ...session,
        displayTitle: displaySessionTitle(session),
        lastActiveLabel: formatSessionTime(session.lastActiveTime)
      }
    ])
  )

  return state.projects.map(project => ({
    ...project,
    name: isDefaultProject(project) ? t('Default project') : project.name,
    sessions: project.sessionIds
      .map(sessionId => sessionMap.get(sessionId))
      .filter(Boolean)
  }))
})

function useWorkspaceStore() {
  return {
    state: readonly(state),
    projectTree,
    initialize,
    refreshWorkspace,
    refreshSessions,
    reviewWorkspaceConflict,
    keepLocalWorkspace,
    loadRemoteWorkspace,
    restoreWorkspaceRecovery,
    importWorkspaceDraft,
    createProject,
    renameProject,
    deleteProject,
    createSessionInProject,
    createSessionInActiveProject,
    renameSession,
    deleteSession,
    setCoordinatorNickname,
    selectProject,
    selectSession,
    toggleProject,
    clear: clearLocalCache
  }
}

async function initialize() {
  const userId = await resolveCurrentUserId()
  if (!userId) return
  const token = getToken()
  if (!token) return

  if (state.initialized && state.currentUserId === userId && workspaceToken === token) return

  if (state.initializing) {
    await state.initializing
    if (state.initialized && state.currentUserId === userId && workspaceToken === token) return
  }

  resetState()
  state.currentUserId = userId
  workspaceToken = token
  const contextVersion = workspaceContextVersion
  state.initializing = bootstrapWorkspace(userId, contextVersion).finally(() => {
    if (!isCurrentWorkspaceContext(userId, contextVersion)) return
    state.initialized = true
    state.initializing = null
  })
  await state.initializing
}

async function bootstrapWorkspace(userId, contextVersion) {
  const scopedMetadata = loadScopedMetadata(userId)
  if (!await waitForWorkspaceSaveQueue(userId, contextVersion)) return
  applyMetadata(scopedMetadata)
  const hasPendingLocalChanges = scopedMetadata?.pendingSync === true
  workspaceBaseRevision = scopedMetadata?.baseRevision ?? null
  workspaceDraftOrigin = scopedMetadata?.origin || (hasPendingLocalChanges ? 'cache' : 'local')
  workspaceRecovery = loadRecoveryMetadata(userId)
  state.recoveryAvailable = Boolean(workspaceRecovery)
  if (hasPendingLocalChanges) {
    markWorkspaceMutation()
    workspaceReviewRequired = scopedMetadata?.reviewRequired === true || !isValidRevision(workspaceBaseRevision)
  }
  try {
    await synchronizeWorkspace(userId, contextVersion)
  } catch (error) {
    if (!isCurrentWorkspaceContext(userId, contextVersion)) return
    state.syncStatus = 'error'
    state.syncError = error?.message || t("Your workspace could not be loaded. Retry synchronization.")
  }
}

async function refreshSessions(options = {}) {
  const { persist = true, expectedUserId = '', expectedContextVersion = workspaceContextVersion, throwOnError = false } = options
  const requestUserId = expectedUserId || state.currentUserId || await resolveCurrentUserId()
  if (!isCurrentWorkspaceContext(requestUserId, expectedContextVersion)) return false
  const mutationVersionBeforeRequest = workspaceMutationVersion
  const res = await eduApi.sessions().catch(error => {
    if (throwOnError) throw error
    return null
  })
  if (!isCurrentWorkspaceContext(requestUserId, expectedContextVersion) || mutationVersionBeforeRequest !== workspaceMutationVersion) return false
  const rows = Array.isArray(res?.data) ? res.data : Array.isArray(res) ? res : null
  if (!rows) {
    if (throwOnError) throw new Error(t("The session list could not be loaded. Retry synchronization."))
    return false
  }

  state.sessions = rows
    .map(session => ({
      sessionId: String(session.sessionId || '').trim(),
      title: String(session.title || '').trim(),
      lastActiveTime: session.lastActiveTime || '',
      messageCount: Number(session.messageCount || 0)
    }))
    .filter(session => session.sessionId)
    .sort((a, b) => String(b.lastActiveTime || '').localeCompare(String(a.lastActiveTime || '')))

  if (!state.conflict) {
    reconcileProjects()
    if (persist) persistMetadata()
  }
  return true
}

async function refreshWorkspace() {
  if (!state.currentUserId) await initialize()
  const userId = state.currentUserId
  if (!userId) throw new Error(t("Sign in again to synchronize your workspace."))
  const contextVersion = workspaceContextVersion
  if (!await waitForWorkspaceSaveQueue(userId, contextVersion)) return false
  if (state.conflict) {
    await reviewWorkspaceConflict()
    return false
  }
  return synchronizeWorkspace(userId, contextVersion)
}

async function synchronizeWorkspace(userId, contextVersion) {
  const mutationVersionBeforeRequest = workspaceMutationVersion
  const hasPendingLocalChanges = workspaceSyncedVersion < workspaceMutationVersion
  let remoteResponse
  try {
    remoteResponse = await eduApi.workspace()
  } catch (error) {
    if (isCurrentWorkspaceContext(userId, contextVersion)) {
      state.syncStatus = 'error'
      state.syncError = error?.message || t("Your workspace could not be loaded. Retry synchronization.")
    }
    throw error
  }
  if (!isCurrentWorkspaceContext(userId, contextVersion)) return false
  const remotePayload = remoteResponse?.data || null
  if (!isValidRevision(remotePayload?.revision)) {
    state.syncStatus = 'error'
    state.syncError = t('The workspace version could not be verified. Keep this page open and retry.')
    throw new Error(state.syncError)
  }
  const changedDuringRequest = mutationVersionBeforeRequest !== workspaceMutationVersion
  if (workspaceReviewRequired || changedDuringRequest || (hasPendingLocalChanges && workspaceBaseRevision !== remotePayload.revision)) {
    enterWorkspaceConflict(remotePayload)
    await refreshSessions({ persist: false, expectedUserId: userId, expectedContextVersion: contextVersion })
    return false
  }
  workspaceRevision = remotePayload.revision
  if (!hasPendingLocalChanges) {
    if (hasWorkspaceData(remotePayload)) {
      applyMetadata(remotePayload)
    } else if (hasCoordinatorNicknameField(remotePayload)) {
      state.coordinatorNickname = normalizeCoordinatorNickname(remotePayload.coordinatorNickname)
    }
    workspaceBaseRevision = workspaceRevision
  }

  try {
    const refreshed = await refreshSessions({ persist: false, expectedUserId: userId, expectedContextVersion: contextVersion, throwOnError: true })
    if (!refreshed) {
      workspaceReviewRequired = true
      state.syncStatus = 'error'
      state.syncError = t('Your workspace changed while loading. Retry synchronization.')
      return false
    }
  } catch (error) {
    if (isCurrentWorkspaceContext(userId, contextVersion)) {
      state.syncStatus = 'error'
      state.syncError = error?.message || t("Your sessions could not be loaded. Retry synchronization.")
    }
    throw error
  }
  if (!isCurrentWorkspaceContext(userId, contextVersion)) return false
  workspaceRemoteReady = true
  persistMetadata()
  if (!await waitForWorkspaceSaveQueue(userId, contextVersion)) return false
  if (state.conflict) return false
  if (workspaceSyncedVersion < workspaceMutationVersion) {
    throw new Error(state.syncError || t("Your latest changes have not been synced. Retry synchronization."))
  }
  return true
}

function isValidRevision(value) {
  return typeof value === 'string' && REVISION_PATTERN.test(value)
}

function enterWorkspaceConflict(remotePayload = null) {
  workspaceRemoteReady = false
  workspaceReviewRequired = true
  state.syncStatus = 'conflict'
  state.syncError = t('The workspace changed on another device. Review before saving.')
  state.conflict = {
    remote: isValidRevision(remotePayload?.revision) ? normalizeMetadata(remotePayload) : null,
    revision: isValidRevision(remotePayload?.revision) ? remotePayload.revision : '',
    loading: false,
    error: ''
  }
  persistScopedMetadata(state.currentUserId, buildMetadataPayload(), true)
}

async function reviewWorkspaceConflict() {
  const userId = state.currentUserId
  const contextVersion = workspaceContextVersion
  requireCurrentWorkspaceContext(userId, contextVersion)
  if (state.conflict?.loading) return false
  if (!state.conflict) enterWorkspaceConflict()
  const conflict = state.conflict
  const resolutionVersion = workspaceResolutionVersion
  conflict.loading = true
  conflict.error = ''
  try {
    const response = await eduApi.workspace()
    if (!isCurrentWorkspaceContext(userId, contextVersion) || resolutionVersion !== workspaceResolutionVersion || state.conflict !== conflict) return false
    if (!isValidRevision(response?.data?.revision)) throw new Error(t('The workspace version could not be verified. Keep this page open and retry.'))
    conflict.remote = normalizeMetadata(response.data)
    conflict.revision = response.data.revision
    return true
  } catch (error) {
    if (isCurrentWorkspaceContext(userId, contextVersion) && state.conflict === conflict) {
      conflict.remote = null
      conflict.revision = ''
      conflict.error = workspaceFailureMessage(error, 'Your workspace could not be loaded. Retry synchronization.')
    }
    return false
  } finally {
    if (isCurrentWorkspaceContext(userId, contextVersion) && state.conflict === conflict) conflict.loading = false
  }
}

async function keepLocalWorkspace() {
  const userId = state.currentUserId
  const contextVersion = workspaceContextVersion
  requireCurrentWorkspaceContext(userId, contextVersion)
  const conflict = state.conflict
  if (!conflict?.remote || !isValidRevision(conflict.revision) || conflict.loading) return false
  const resolutionVersion = ++workspaceResolutionVersion
  const mutationVersion = workspaceMutationVersion
  const payload = buildMetadataPayload()
  conflict.loading = true
  conflict.error = ''
  persistScopedMetadata(userId, payload, true)
  try {
    const response = await eduApi.saveWorkspace({ ...payload, revision: conflict.revision })
    if (!isCurrentWorkspaceContext(userId, contextVersion) || resolutionVersion !== workspaceResolutionVersion) return false
    if (!isValidRevision(response?.data?.revision)) throw new Error(t('The workspace version could not be verified. Keep this page open and retry.'))
    workspaceRevision = response.data.revision
    workspaceBaseRevision = workspaceRevision
    workspaceSyncedVersion = mutationVersion
    workspaceRemoteReady = true
    workspaceReviewRequired = false
    state.conflict = null
    state.syncError = ''
    if (workspaceMutationVersion > mutationVersion) persistMetadata()
    else {
      state.syncStatus = 'synced'
      persistScopedMetadata(userId, buildMetadataPayload(), false)
    }
    return true
  } catch (error) {
    if (!isCurrentWorkspaceContext(userId, contextVersion) || resolutionVersion !== workspaceResolutionVersion) return false
    if (isWorkspaceConflict(error)) {
      enterWorkspaceConflict()
      state.conflict.error = t('The remote workspace changed again. Review its latest version before choosing.')
    } else {
      conflict.error = workspaceFailureMessage(error, 'Your latest changes have not been synced. Retry synchronization.')
    }
    return false
  } finally {
    if (isCurrentWorkspaceContext(userId, contextVersion) && state.conflict === conflict) conflict.loading = false
  }
}

async function loadRemoteWorkspace() {
  const userId = state.currentUserId
  const contextVersion = workspaceContextVersion
  requireCurrentWorkspaceContext(userId, contextVersion)
  const conflict = state.conflict
  if (!conflict?.remote || !isValidRevision(conflict.revision) || conflict.loading) return false
  workspaceResolutionVersion += 1
  preserveRecoveryMetadata(userId)
  applyMetadata(conflict.remote)
  workspaceRevision = conflict.revision
  workspaceBaseRevision = workspaceRevision
  workspaceReviewRequired = false
  workspaceRemoteReady = true
  markWorkspaceMutation()
  workspaceSyncedVersion = workspaceMutationVersion
  state.conflict = null
  state.syncStatus = 'synced'
  state.syncError = ''
  persistScopedMetadata(userId, buildMetadataPayload(), false)
  await refreshSessions({ persist: false, expectedUserId: userId, expectedContextVersion: contextVersion })
  return isCurrentWorkspaceContext(userId, contextVersion)
}

async function restoreWorkspaceRecovery() {
  const userId = state.currentUserId
  const contextVersion = workspaceContextVersion
  requireCurrentWorkspaceContext(userId, contextVersion)
  if (state.conflict?.loading) return false
  const recovery = workspaceRecovery || loadRecoveryMetadata(userId)
  if (!recovery) return false
  workspaceResolutionVersion += 1
  if (workspaceSyncedVersion < workspaceMutationVersion) preserveRecoveryMetadata(userId)
  applyMetadata(recovery)
  workspaceBaseRevision = recovery.baseRevision ?? null
  workspaceDraftOrigin = recovery.origin || 'recovery'
  markWorkspaceMutation()
  enterWorkspaceConflict()
  await reviewWorkspaceConflict()
  return isCurrentWorkspaceContext(userId, contextVersion)
}

async function importWorkspaceDraft(payload) {
  validateImportedWorkspace(payload)
  if (!state.currentUserId || !isCurrentWorkspaceContext(state.currentUserId, workspaceContextVersion)) {
    throw new Error(t('Your account or workspace changed. Refresh before trying again.'))
  }
  if (state.conflict?.loading) throw new Error(t('Wait for the current workspace operation to finish.'))
  const userId = state.currentUserId
  const contextVersion = workspaceContextVersion
  workspaceResolutionVersion += 1
  if (workspaceSyncedVersion < workspaceMutationVersion) preserveRecoveryMetadata(userId)
  applyMetadata(payload)
  workspaceBaseRevision = Object.prototype.hasOwnProperty.call(payload, 'baseRevision') ? payload.baseRevision : payload.revision ?? null
  workspaceDraftOrigin = payload.origin || 'import'
  markWorkspaceMutation()
  enterWorkspaceConflict()
  await reviewWorkspaceConflict()
  return isCurrentWorkspaceContext(userId, contextVersion)
}

function validateImportedWorkspace(payload) {
  const fail = () => { throw new Error(t('Workspace JSON contains invalid fields or exceeds the supported limits.')) }
  const object = value => value !== null && typeof value === 'object' && !Array.isArray(value)
  const text = (value, limit, empty = false) => {
    if (typeof value !== 'string' || (!empty && !value.trim()) || value !== value.trim() || [...value].length > limit || CONTROL_CHARACTER_PATTERN.test(value)) fail()
  }
  const allowed = new Set(['projects', 'sessionNames', 'coordinatorNickname', 'activeProjectId', 'activeSessionId', 'revision', 'baseRevision', 'origin', 'pendingSync', 'reviewRequired', 'savedAt'])
  if (!object(payload) || Object.keys(payload).some(key => !allowed.has(key)) || !Array.isArray(payload.projects) || payload.projects.length > 256) fail()
  const projectIds = new Set()
  const projectFields = new Set(['id', 'name', 'sessionIds', 'collapsed', 'createdAt'])
  let references = 0
  for (const project of payload.projects) {
    if (!object(project) || Object.keys(project).some(key => !projectFields.has(key))) fail()
    text(project.id, 128)
    text(project.name, 200)
    if (projectIds.has(project.id) || !Array.isArray(project.sessionIds)) fail()
    projectIds.add(project.id)
    const ids = new Set()
    for (const id of project.sessionIds) {
      text(id, 128)
      if (ids.has(id) || ++references > 10000) fail()
      ids.add(id)
    }
    if ('collapsed' in project && typeof project.collapsed !== 'boolean') fail()
    if ('createdAt' in project) text(project.createdAt, 128, true)
  }
  if ('sessionNames' in payload) {
    if (!object(payload.sessionNames) || Object.keys(payload.sessionNames).length > 5000) fail()
    for (const [id, name] of Object.entries(payload.sessionNames)) {
      text(id, 128)
      text(name, 200)
      if (++references > 10000) fail()
    }
  }
  for (const key of ['activeProjectId', 'activeSessionId']) if (key in payload) text(payload[key], 128, true)
  if ('coordinatorNickname' in payload) text(payload.coordinatorNickname, 20)
  for (const key of ['baseRevision', 'revision']) if (payload[key] != null) text(payload[key], 128, true)
  if ('origin' in payload) text(payload.origin, 2048, true)
  let bytes = 0
  for (const character of JSON.stringify(payload)) {
    const point = character.codePointAt(0)
    bytes += point <= 0x7f ? 1 : point <= 0x7ff ? 2 : point <= 0xffff ? 3 : 4
    if (bytes > 1024 * 1024) fail()
  }
}

function createProject(name = '') {
  const project = {
    id: createId('project'),
    name: name.trim() || createProjectName(),
    sessionIds: [],
    collapsed: false,
    createdAt: new Date().toISOString()
  }

  state.projects.unshift(project)
  state.activeProjectId = project.id
  persistMetadata()
  return project
}

function renameProject(projectId, name) {
  const project = state.projects.find(item => item.id === projectId)
  if (!project) return

  const nextName = name.trim()
  if (!nextName) return

  project.name = nextName
  persistMetadata()
}

async function deleteProject(projectId) {
  const requestUserId = state.currentUserId
  const requestContextVersion = workspaceContextVersion
  requireCurrentWorkspaceContext(requestUserId, requestContextVersion)
  const project = state.projects.find(item => item.id === projectId)
  if (!project) return

  const sessionIds = [...project.sessionIds]
  for (const sessionId of sessionIds) {
    await deleteSession(sessionId, { persist: false, allowEmptyProject: true })
    requireCurrentWorkspaceContext(requestUserId, requestContextVersion)
  }

  state.projects = state.projects.filter(item => item.id !== projectId)
  if (!state.projects.length) {
    createProject(DEFAULT_PROJECT_NAME)
  }

  normalizeActiveSelection()
  persistMetadata()
}

async function createSessionInProject(projectId) {
  const requestUserId = state.currentUserId
  const requestContextVersion = workspaceContextVersion
  requireCurrentWorkspaceContext(requestUserId, requestContextVersion)
  const targetProjectId = ensureProject(projectId || state.activeProjectId).id
  const res = await eduApi.newSession()
  requireCurrentWorkspaceContext(requestUserId, requestContextVersion)
  const newSessionId = String(res?.data?.sessionId || res?.sessionId || '').trim()
  if (!newSessionId) return ''
  const targetProject = state.projects.find(project => project.id === targetProjectId) || ensureProject(state.activeProjectId)

  state.sessions.unshift({
    sessionId: newSessionId,
    title: '',
    lastActiveTime: new Date().toISOString(),
    messageCount: 0
  })

  targetProject.sessionIds = [newSessionId, ...targetProject.sessionIds.filter(id => id !== newSessionId)]
  targetProject.collapsed = false
  state.activeProjectId = targetProject.id
  state.activeSessionId = newSessionId
  markSessionSelectionChanged()
  persistMetadata()
  return newSessionId
}

async function createSessionInActiveProject() {
  return createSessionInProject(state.activeProjectId)
}

function renameSession(sessionId, name) {
  const nextName = name.trim()
  if (!nextName) return

  state.sessionNames[sessionId] = nextName
  persistMetadata()
}

async function setCoordinatorNickname(value) {
  const nextNickname = validateCoordinatorNickname(value)
  if (nextNickname === state.coordinatorNickname) return nextNickname
  const requestUserId = state.currentUserId
  const requestContextVersion = workspaceContextVersion
  if (!requestUserId) throw new Error(t("The current account has not been initialized yet., Refresh and try again."))

  state.coordinatorNickname = nextNickname
  markWorkspaceMutation()
  if (!workspaceRemoteReady) workspaceReviewRequired = true
  const payload = buildMetadataPayload()

  persistScopedMetadata(requestUserId, payload)
  await enqueueWorkspaceSave(requestUserId, payload, { throwOnError: true, contextVersion: requestContextVersion })
  if (!isCurrentWorkspaceContext(requestUserId, requestContextVersion)) {
    throw new Error(t("The login account has been switched, The saved title result is not applied to the current page."))
  }
  return nextNickname
}

async function deleteSession(sessionId, options = {}) {
  const requestUserId = state.currentUserId
  const requestContextVersion = workspaceContextVersion
  requireCurrentWorkspaceContext(requestUserId, requestContextVersion)
  const { persist = true, allowEmptyProject = false } = options
  const previousActiveSessionId = state.activeSessionId

  await eduApi.deleteSession(sessionId)
  requireCurrentWorkspaceContext(requestUserId, requestContextVersion)

  state.sessions = state.sessions.filter(item => item.sessionId !== sessionId)
  delete state.sessionNames[sessionId]

  state.projects.forEach(project => {
    project.sessionIds = project.sessionIds.filter(id => id !== sessionId)
  })

  if (!allowEmptyProject && !state.projects.length) {
    createProject(DEFAULT_PROJECT_NAME)
  }

  normalizeActiveSelection()
  if (state.activeSessionId !== previousActiveSessionId) {
    markSessionSelectionChanged()
  }

  if (persist) persistMetadata()
  else markWorkspaceMutation()
}

function selectProject(projectId) {
  const project = ensureProject(projectId)
  state.activeProjectId = project.id
  project.collapsed = false

  if (project.sessionIds.length && !project.sessionIds.includes(state.activeSessionId)) {
    state.activeSessionId = project.sessionIds[0]
  } else if (!project.sessionIds.length) {
    state.activeSessionId = ''
  }

  markSessionSelectionChanged()
  persistMetadata()
}

function selectSession(projectId, sessionId) {
  const project = ensureProject(projectId)
  project.collapsed = false
  state.activeProjectId = project.id
  state.activeSessionId = sessionId
  markSessionSelectionChanged()
  persistMetadata()
}

function toggleProject(projectId) {
  const project = state.projects.find(item => item.id === projectId)
  if (!project) return

  project.collapsed = !project.collapsed
  persistMetadata()
}

async function resolveCurrentUserId() {
  const tokenAtStart = getToken()
  if (!tokenAtStart) return ''
  const info = await authApi.getInfo().catch(() => null)
  if (!info || tokenAtStart !== getToken()) return ''
  const user = info?.user || null
  if (!user?.userId) return ''

  setAuthProfile({
    userId: user.userId,
    userName: user.userName || '',
    nickName: user.nickName || '',
    roles: Array.isArray(info?.roles) ? info.roles : [],
    userType: info?.userType || ''
  })

  return String(user.userId)
}

function resetState() {
  state.initialized = false
  state.initializing = null
  state.currentUserId = ''
  state.sessions = []
  state.projects = []
  state.sessionNames = {}
  state.coordinatorNickname = DEFAULT_COORDINATOR_NICKNAME
  state.activeProjectId = ''
  state.activeSessionId = ''
  workspaceMutationVersion = 0
  workspaceSyncedVersion = 0
  workspaceContextVersion += 1
  workspaceToken = ''
  workspaceRemoteReady = false
  workspaceRevision = ''
  workspaceBaseRevision = null
  workspaceReviewRequired = false
  workspaceResolutionVersion += 1
  workspaceRecovery = null
  workspaceDraftOrigin = 'local'
  workspaceSaveQueue = Promise.resolve()
  state.syncStatus = 'idle'
  state.syncError = ''
  state.localCacheAvailable = true
  state.conflict = null
  state.recoveryAvailable = false
  state.recoveryDurable = true
}

function clearLocalCache() {
  const userId = state.currentUserId
  resetState()
  if (!userId) return
  try {
    localStorage.removeItem(storageKeyForUser(userId))
    localStorage.removeItem(recoveryKeyForUser(userId))
    localStorage.removeItem(`eduai-sidebar-layout-v1:${userId}`)
  } catch {
    // Browser storage can be disabled; the authenticated in-memory state is cleared.
  }
}

function applyMetadata(payload) {
  const normalized = normalizeMetadata(payload)
  state.projects = normalized.projects
  state.sessionNames = normalized.sessionNames
  state.coordinatorNickname = normalized.coordinatorNickname
  state.activeProjectId = normalized.activeProjectId
  state.activeSessionId = normalized.activeSessionId
}

function normalizeMetadata(payload) {
  return {
    projects: Array.isArray(payload?.projects) && payload.projects.length
      ? payload.projects.map(normalizeProject)
      : [createSeedProject()],
    sessionNames: normalizeSessionNames(payload?.sessionNames),
    coordinatorNickname: normalizeCoordinatorNickname(payload?.coordinatorNickname),
    activeProjectId: String(payload?.activeProjectId || ''),
    activeSessionId: String(payload?.activeSessionId || '')
  }
}

function normalizeCoordinatorNickname(value) {
  const nickname = String(value || '').trim()
  if (!nickname || CONTROL_CHARACTER_PATTERN.test(nickname)) return DEFAULT_COORDINATOR_NICKNAME
  return [...nickname].slice(0, MAX_COORDINATOR_NICKNAME_LENGTH).join('')
}

function validateCoordinatorNickname(value) {
  const nickname = String(value || '').trim()
  if (!nickname) throw new Error(t("AI Assistant name cannot be empty."))
  if (CONTROL_CHARACTER_PATTERN.test(nickname)) throw new Error(t("AI Assistant title cannot contain control characters."))
  if ([...nickname].length > MAX_COORDINATOR_NICKNAME_LENGTH) {
    throw new Error(t("AI The assistants title cannot exceed {0}  characters.", [MAX_COORDINATOR_NICKNAME_LENGTH]))
  }
  return nickname
}

function normalizeSessionNames(value) {
  if (!value || typeof value !== 'object') return Object.create(null)

  return Object.entries(value).reduce((acc, [sessionId, name]) => {
    const nextSessionId = String(sessionId || '').trim()
    const nextName = String(name || '').trim()
    if (nextSessionId && nextName) {
      acc[nextSessionId] = nextName
    }
    return acc
  }, Object.create(null))
}

function buildMetadataPayload() {
  return {
    projects: state.projects.map(project => ({
      id: project.id,
      name: project.name,
      sessionIds: [...project.sessionIds],
      collapsed: !!project.collapsed,
      createdAt: project.createdAt || new Date().toISOString()
    })),
    sessionNames: { ...state.sessionNames },
    coordinatorNickname: state.coordinatorNickname,
    activeProjectId: state.activeProjectId,
    activeSessionId: state.activeSessionId
  }
}

function persistMetadata() {
  markWorkspaceMutation()
  if (!workspaceRemoteReady && !state.conflict) workspaceReviewRequired = true
  const payload = buildMetadataPayload()
  persistScopedMetadata(state.currentUserId, payload, true)
  enqueueWorkspaceSave(state.currentUserId, payload)
}

function markWorkspaceMutation() {
  workspaceMutationVersion += 1
}

async function waitForWorkspaceSaveQueue(userId, contextVersion = workspaceContextVersion) {
  while (isCurrentWorkspaceContext(userId, contextVersion)) {
    const pendingQueue = workspaceSaveQueue
    await pendingQueue.catch(() => null)
    if (!isCurrentWorkspaceContext(userId, contextVersion)) return false
    if (pendingQueue === workspaceSaveQueue) return true
  }
  return false
}

function enqueueWorkspaceSave(userId, payload, options = {}) {
  const {
    throwOnError = false,
    mutationVersion = workspaceMutationVersion,
    contextVersion = workspaceContextVersion
  } = options
  const resolutionVersion = workspaceResolutionVersion
  const snapshot = JSON.parse(JSON.stringify(payload))
  if (!workspaceRemoteReady || state.conflict) {
    if (!state.conflict) {
      state.syncStatus = 'error'
      state.syncError = t("Load your workspace before syncing local changes. Retry synchronization.")
    }
    const error = new Error(state.syncError)
    return throwOnError ? Promise.reject(error) : Promise.resolve(null)
  }
  state.syncStatus = 'saving'
  state.syncError = ''

  const saveOperation = workspaceSaveQueue
    .catch(() => null)
    .then(() => {
      if (!isCurrentWorkspaceContext(userId, contextVersion) || resolutionVersion !== workspaceResolutionVersion || state.conflict || !workspaceRemoteReady) return null
      // Resolve the expected revision at execution time, after earlier queued writes complete.
      return eduApi.saveWorkspace({ ...snapshot, revision: workspaceRevision }).then(result => {
        if (isCurrentWorkspaceContext(userId, contextVersion) && resolutionVersion === workspaceResolutionVersion) {
          if (!isValidRevision(result?.data?.revision)) throw new Error(t('The workspace version could not be verified. Keep this page open and retry.'))
          workspaceRevision = result.data.revision
          workspaceBaseRevision = workspaceRevision
          workspaceSyncedVersion = Math.max(workspaceSyncedVersion, mutationVersion)
          if (workspaceSyncedVersion >= workspaceMutationVersion) {
            state.syncStatus = 'synced'
            state.syncError = ''
            persistScopedMetadata(userId, buildMetadataPayload(), false)
          } else {
            persistScopedMetadata(userId, buildMetadataPayload(), true)
          }
        }
        return result
      })
    }).catch(error => {
      if (isCurrentWorkspaceContext(userId, contextVersion) && resolutionVersion === workspaceResolutionVersion) {
        if (isWorkspaceConflict(error)) enterWorkspaceConflict()
        else {
          state.syncStatus = 'error'
          state.syncError = error?.message || t("Your latest changes have not been synced.")
        }
      }
      throw error
    })

  workspaceSaveQueue = saveOperation.catch(() => null)
  return throwOnError ? saveOperation : workspaceSaveQueue
}

function loadScopedMetadata(userId) {
  if (!userId) return null

  try {
    const raw = localStorage.getItem(storageKeyForUser(userId))
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

function persistScopedMetadata(userId, payload, pendingSync = true) {
  if (!userId) return
  try {
    localStorage.setItem(storageKeyForUser(userId), JSON.stringify({ ...payload, pendingSync, baseRevision: workspaceBaseRevision, origin: workspaceDraftOrigin, reviewRequired: workspaceReviewRequired }))
    state.localCacheAvailable = state.recoveryDurable
  } catch {
    state.localCacheAvailable = false
  }
}

function storageKeyForUser(userId) {
  return `${STORAGE_KEY_PREFIX}:${userId}`
}

function isCurrentWorkspaceContext(userId, contextVersion) {
  return Boolean(
    userId &&
    userId === state.currentUserId &&
    contextVersion === workspaceContextVersion &&
    workspaceToken &&
    workspaceToken === getToken()
  )
}

function isWorkspaceConflict(error) {
  return error?.code === 409 && error?.status === 409
}

function workspaceFailureMessage(error, fallback) {
  return error instanceof WorkspaceApiError ? error.message : t(fallback)
}

function recoveryKeyForUser(userId) {
  return STORAGE_KEY_PREFIX + '-recovery:' + userId
}

function loadRecoveryMetadata(userId) {
  try {
    const raw = localStorage.getItem(recoveryKeyForUser(userId))
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

function preserveRecoveryMetadata(userId) {
  workspaceRecovery = {
    ...buildMetadataPayload(), baseRevision: workspaceBaseRevision, origin: workspaceDraftOrigin, savedAt: new Date().toISOString()
  }
  state.recoveryAvailable = true
  state.recoveryDurable = false
  try {
    localStorage.setItem(recoveryKeyForUser(userId), JSON.stringify(workspaceRecovery))
    state.recoveryDurable = true
  } catch {
    state.localCacheAvailable = false
  }
}

function requireCurrentWorkspaceContext(userId, contextVersion) {
  if (!isCurrentWorkspaceContext(userId, contextVersion)) {
    throw new Error(t("Your account or workspace changed. Refresh before trying again."))
  }
}

function hasWorkspaceData(payload) {
  if (!payload) return false
  if (Array.isArray(payload.projects) && payload.projects.length) return true
  if (payload.sessionNames && Object.keys(payload.sessionNames).length) return true
  return Boolean(payload.activeProjectId || payload.activeSessionId)
}

function hasCoordinatorNicknameField(payload) {
  return Boolean(payload && Object.prototype.hasOwnProperty.call(payload, 'coordinatorNickname'))
}

function reconcileProjects() {
  if (!state.projects.length) {
    state.projects = [createSeedProject()]
  }

  const knownSessionIds = new Set(state.sessions.map(item => item.sessionId))
  const assignedSessionIds = new Set()

  state.projects = state.projects.map(project => {
    const uniqueSessionIds = []

    project.sessionIds.forEach(sessionId => {
      if (!knownSessionIds.has(sessionId) || assignedSessionIds.has(sessionId)) return
      uniqueSessionIds.push(sessionId)
      assignedSessionIds.add(sessionId)
    })

    return {
      ...normalizeProject(project),
      sessionIds: uniqueSessionIds
    }
  })

  mergeLegacyDefaultProjects()

  let keptEmptyDefaultProject = false
  state.projects = state.projects.filter(project => {
    const isEmptyDefaultProject = isDefaultProject(project) && project.sessionIds.length === 0
    if (!isEmptyDefaultProject) return true
    if (keptEmptyDefaultProject) return false
    keptEmptyDefaultProject = true
    return true
  })

  const targetProject = state.projects.find(project => project.id === state.activeProjectId) || state.projects[0]
  state.sessions.forEach(session => {
    if (assignedSessionIds.has(session.sessionId)) return
    targetProject.sessionIds.push(session.sessionId)
  })

  normalizeActiveSelection()
}

function normalizeActiveSelection() {
  const project = state.projects.find(item => item.id === state.activeProjectId) || state.projects[0]
  state.activeProjectId = project?.id || ''

  const activeSessionExists = state.sessions.some(item => item.sessionId === state.activeSessionId)
  if (activeSessionExists) return

  if (project?.sessionIds?.length) {
    state.activeSessionId = project.sessionIds[0]
    return
  }

  state.activeSessionId = state.sessions[0]?.sessionId || ''
}

function ensureProject(projectId) {
  if (!projectId) {
    if (state.projects[0]) return state.projects[0]
    const seed = createSeedProject()
    state.projects = [seed]
    return seed
  }

  const existing = state.projects.find(item => item.id === projectId)
  if (existing) return existing

  return createProject(projectId ? UNTITLED_PROJECT_NAME : DEFAULT_PROJECT_NAME)
}

function displaySessionTitle(session) {
  const alias = String(state.sessionNames[session.sessionId] || '').trim()
  if (alias) return alias
  if (session.title) return session.title
  return NEW_SESSION_NAME
}

function formatSessionTime(value) {
  if (!value) return ''

  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''

  const now = new Date()
  const sameDay = date.toDateString() === now.toDateString()
  if (sameDay) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', hour12: false })
  }

  return date.toLocaleDateString('zh-CN', { month: 'numeric', day: 'numeric' })
}

function normalizeProject(project) {
  return {
    id: String(project?.id || createId('project')),
    name: String(project?.name || createProjectName()),
    sessionIds: Array.isArray(project?.sessionIds) ? [...new Set(project.sessionIds.map(String).filter(Boolean))] : [],
    collapsed: Boolean(project?.collapsed),
    createdAt: project?.createdAt || new Date().toISOString()
  }
}

function mergeLegacyDefaultProjects() {
  const defaultProjects = state.projects.filter(isDefaultProject)
  if (defaultProjects.length <= 1) return

  const canonicalProject =
    defaultProjects.find(project => project.id === state.activeProjectId) ||
    defaultProjects[0]
  const mergedSessionIds = []
  const seenSessionIds = new Set()

  defaultProjects.forEach(project => {
    project.sessionIds.forEach(sessionId => {
      if (seenSessionIds.has(sessionId)) return
      seenSessionIds.add(sessionId)
      mergedSessionIds.push(sessionId)
    })
    if (project.id === state.activeProjectId) {
      state.activeProjectId = canonicalProject.id
    }
  })

  canonicalProject.name = DEFAULT_PROJECT_NAME
  canonicalProject.sessionIds = mergedSessionIds
  canonicalProject.collapsed = defaultProjects.every(project => project.collapsed)
  canonicalProject.createdAt = defaultProjects
    .map(project => project.createdAt)
    .filter(Boolean)
    .sort()[0] || canonicalProject.createdAt

  state.projects = state.projects.filter(project => !isDefaultProject(project) || project.id === canonicalProject.id)
}

function isDefaultProject(project) {
  return project?.name === DEFAULT_PROJECT_NAME
}

function createSeedProject() {
  return {
    id: createId('project'),
    name: DEFAULT_PROJECT_NAME,
    sessionIds: [],
    collapsed: false,
    createdAt: new Date().toISOString()
  }
}

function createProjectName() {
  return t('project {0}', [state.projects.length + 1])
}

function createId(prefix) {
  return `${prefix}-${Math.random().toString(36).slice(2, 8)}-${Date.now().toString(36)}`
}

function markSessionSelectionChanged() {
  state.sessionSelectionVersion += 1
}

export { DEFAULT_COORDINATOR_NICKNAME, MAX_COORDINATOR_NICKNAME_LENGTH, useWorkspaceStore }
