<template>
  <section class="page settings-page">
    <div class="page-title-row settings-header">
      <div>
        <h2>My account</h2>
      </div>
    </div>

    <div class="settings-shell">
      <aside class="settings-tabs panel">
        <button
          v-for="item in sections"
          :key="item.key"
          type="button"
          class="settings-tab"
          :class="{ active: activeSection === item.key }"
          @click="switchSection(item.key)"
        >
          <span class="material-symbols-outlined">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
        </button>
      </aside>

      <div class="settings-content">
        <section v-if="activeSection === 'user'" class="panel settings-panel">
          <div class="profile-hero">
            <button
              class="profile-avatar-button"
              type="button"
              :disabled="avatarUploading"
              :aria-label="avatarUploading ?'Uploading avatar' : 'Change avatar'"
              title="Change avatar"
              @click="openAvatarPicker"
            >
              <img v-if="avatarUrl" :src="avatarUrl" :alt="`Avatar for ${profile.nickName || profile.userName || 'current account'}`" />
              <span v-else class="profile-avatar-fallback" aria-hidden="true">{{ profileInitial }}</span>
              <span class="profile-avatar-action" aria-hidden="true">
                <span class="material-symbols-outlined" :class="{ spinning: avatarUploading }">{{ avatarUploading ?'progress_activity' : 'photo_camera' }}</span>
              </span>
            </button>
            <input ref="avatarInput" class="visually-hidden" type="file" accept="image/jpeg,image/png,image/gif" aria-label="Select avatar picture" @change="handleAvatarChange" />
            <div>
              <span class="section-kicker">Account information</span>
              <h3>Profile</h3>
              <p>Your avatar and nickname are saved to your signed-in account.</p>
            </div>
            <button class="ghost-button avatar-change-button" type="button" :disabled="avatarUploading" @click="openAvatarPicker">
              <span class="material-symbols-outlined">image</span>
              {{ avatarUploading ?'Uploading' : 'Change avatar' }}
            </button>
          </div>

          <div class="profile-form-grid">
            <label class="profile-field">
              <span>Nickname</span>
              <input v-model.trim="nickNameDraft" class="control" maxlength="30" autocomplete="nickname" placeholder="Enter your display name" />
              <small>Up to 30 characters.</small>
            </label>
            <article class="profile-account-card">
              <div>
                <span class="info-label">Login account</span>
                <strong>{{ profile.userName || 'Current account' }}</strong>
                <small>Your sign-in username cannot be changed here.</small>
              </div>
              <span class="material-symbols-outlined" aria-hidden="true">verified_user</span>
            </article>
          </div>

          <section class="coordinator-name-section" aria-labelledby="coordinator-name-title">
            <header>
              <div>
                <span class="section-kicker">AI Assistant</span>
                <h3 id="coordinator-name-title">Coordinator name</h3>
                <p>Choose how the coordinator appears in your workspace.</p>
              </div>
              <span class="material-symbols-outlined" aria-hidden="true">smart_toy</span>
            </header>

            <div class="coordinator-name-layout">
              <div class="coordinator-name-editor">
                <label for="coordinator-nickname">AI assistant name</label>
                <input
                  id="coordinator-nickname"
                  v-model="coordinatorNicknameDraft"
                  class="control"
                  type="text"
                  autocomplete="off"
                  placeholder="e.g. Study partner"
                  :aria-invalid="Boolean(coordinatorNicknameError)"
                  aria-describedby="coordinator-nickname-help"
                  @input="coordinatorFeedback = null"
                  @keydown.enter.prevent="saveCoordinatorNickname"
                />
                <div id="coordinator-nickname-help" class="coordinator-name-help">
                  <small :class="{ error: coordinatorNicknameError }">{{ coordinatorNicknameError || 'Up to 20 characters. Saved to your account.' }}</small>
                  <small>{{ coordinatorNicknameLength }} / 20</small>
                </div>
              </div>

              <div class="coordinator-name-preview" aria-label="Chat title preview">
                <span class="material-symbols-outlined" aria-hidden="true">smart_toy</span>
                <div>
                  <small>Chat preview</small>
                  <strong>{{ coordinatorNicknamePreview }}</strong>
                  <p>I will coordinate the right specialists for your learning task.</p>
                </div>
              </div>
            </div>

            <footer class="coordinator-name-actions">
              <p v-if="coordinatorFeedback" class="profile-feedback" :class="coordinatorFeedback.type" :role="coordinatorFeedback.type === 'error' ?'alert' : 'status'" aria-live="polite">{{ coordinatorFeedback.text }}</p>
              <small v-else>Saved to your account across devices. Specialist names stay unchanged.</small>
              <div>
                <button class="ghost-button" type="button" :disabled="coordinatorSaving || coordinatorIsDefault" @click="restoreCoordinatorNickname">
                  <span class="material-symbols-outlined" aria-hidden="true">restart_alt</span>
                  Restore default
                </button>
                <button class="primary-button" type="button" :disabled="!canSaveCoordinatorNickname || coordinatorSaving" @click="saveCoordinatorNickname">
                  <span class="material-symbols-outlined" :class="{ spinning: coordinatorSaving }" aria-hidden="true">{{ coordinatorSaving ?'progress_activity' : 'save' }}</span>
                  {{ coordinatorSaving ?'Saving' : 'Save name' }}
                </button>
              </div>
            </footer>
          </section>

          <section class="profile-bio-card" aria-labelledby="profile-bio-title">
            <header>
              <div>
                <span class="section-kicker">Introduce yourself</span>
                <h3 id="profile-bio-title">Personal profile</h3>
                <p>Share your learning interests and goals.</p>
              </div>
              <span class="material-symbols-outlined" aria-hidden="true">badge</span>
            </header>
            <label class="profile-bio-field" for="profile-bio">
              <span class="visually-hidden">Personal profile</span>
              <textarea
                id="profile-bio"
                v-model="bioDraft"
                class="control"
                maxlength="240"
                rows="5"
                placeholder="e.g. I am preparing for an algorithm competition and learn best through diagrams, code examples, and step-by-step exercises."
              ></textarea>
              <small>{{ bioDraft.length }} / 240</small>
            </label>
            <footer class="profile-bio-actions">
              <div>
                <p v-if="bioFeedback" class="profile-feedback" :class="bioFeedback.type" role="status" aria-live="polite">{{ bioFeedback.text }}</p>
              </div>
              <div>
                <button class="ghost-button" type="button" :disabled="!bioDraft || bioSaving" @click="clearBioDraft">Clear</button>
                <button class="primary-button bio-save-button" type="button" :disabled="!canSaveBio || bioSaving" @click="saveBio">
                  <span class="material-symbols-outlined" :class="{ spinning: bioSaving }">{{ bioSaving ?'progress_activity' : 'save' }}</span>
                  {{ bioSaving ?'Saving' : 'Save bio' }}
                </button>
              </div>
            </footer>
          </section>

          <section class="profile-session-card" aria-label="Login status">
            <div class="profile-session-copy">
              <span class="profile-session-status"><span aria-hidden="true"></span>Currently logged in</span>
              <strong>{{ profile.userName || 'Current account' }}</strong>
              <small>Sign in again to access your resources and sessions.</small>
            </div>
            <button class="danger-button profile-logout-button" type="button" @click="requestLogout($event.currentTarget)">
              <span class="material-symbols-outlined">logout</span>
              Log out
            </button>
          </section>

          <footer class="profile-actions">
            <p v-if="profileFeedback" class="profile-feedback" :class="profileFeedback.type" role="status" aria-live="polite">{{ profileFeedback.text }}</p>
            <span v-else></span>
            <button class="primary-button" type="button" :disabled="!canSaveProfile || profileSaving" @click="saveProfile">
              <span class="material-symbols-outlined" :class="{ spinning: profileSaving }">{{ profileSaving ?'progress_activity' : 'save' }}</span>
              {{ profileSaving ?'Saving' : 'Save nickname' }}
            </button>
          </footer>
        </section>

        <section v-else-if="activeSection === 'menu'" class="panel settings-panel">
          <div class="section-heading">
            <div>
              <h3>Menu</h3>
              <p>Choose which navigation items to show. Chat is always available.</p>
            </div>
          </div>

          <div class="menu-list">
            <article v-for="(item, index) in menuItems" :key="item.key" class="menu-item">
              <div>
                <strong>{{ item.label }}</strong>
                <small>{{ item.note }}</small>
              </div>
              <div class="menu-item-actions">
                <div class="menu-order-actions" aria-label="Adjust menu order">
                  <button class="icon-button menu-order-button" type="button" :disabled="index === 0" :aria-label="`Move ${item.label} up`" :title="`Move ${item.label} up`" @click="moveMenuItem(item.key, 'up')">
                    <span class="material-symbols-outlined">arrow_upward</span>
                  </button>
                  <button class="icon-button menu-order-button" type="button" :disabled="index === menuItems.length - 1" :aria-label="`Move ${item.label} down`" :title="`Move ${item.label} down`" @click="moveMenuItem(item.key, 'down')">
                    <span class="material-symbols-outlined">arrow_downward</span>
                  </button>
                </div>
                <label class="menu-toggle">
                  <span class="visually-hidden">Show {{ item.label }}</span>
                  <input :checked="item.enabled" type="checkbox" :disabled="item.required" @change="setMenuEnabled(item.key, $event.target.checked)" />
                </label>
              </div>
            </article>
          </div>
          <p class="preferences-save-status" role="status" aria-live="polite">
            <span class="material-symbols-outlined" aria-hidden="true">task_alt</span>
            {{ preferencesSaveStatus }}
          </p>
        </section>

        <section v-else class="panel settings-panel">
          <div class="section-heading">
            <div>
              <h3>Settings</h3>
              <p>Notifications, synchronization, and focus mode.</p>
            </div>
          </div>

          <div class="menu-list">
            <label class="menu-item">
              <div>
                <strong>Notifications</strong>
                <small>Display the system notification entry and unread reminders at the top.</small>
              </div>
              <input :checked="notificationsEnabled" type="checkbox" @change="setPreference('notificationsEnabled', $event.target.checked)" />
            </label>
            <label class="menu-item">
              <div>
                <strong>Automatic synchronization</strong>
                <small>Refresh projects and sessions when you return, and every 10 minutes.</small>
              </div>
              <input :checked="autoSyncEnabled" type="checkbox" @change="setPreference('autoSyncEnabled', $event.target.checked)" />
            </label>
            <label class="menu-item">
              <div>
                <strong>Focus mode</strong>
                <small>Hide notification and agent shortcuts.</small>
              </div>
              <input :checked="focusMode" type="checkbox" @change="setPreference('focusMode', $event.target.checked)" />
            </label>
          </div>
          <p class="preferences-save-status" role="status" aria-live="polite">
            <span class="material-symbols-outlined" aria-hidden="true">task_alt</span>
            {{ preferencesSaveStatus }}
          </p>
        </section>
      </div>
    </div>

    <div v-if="logoutDialogOpen" class="profile-logout-scrim" role="presentation" @click.self="cancelLogout">
      <section ref="logoutDialog" class="profile-logout-dialog" role="dialog" aria-modal="true" aria-labelledby="profile-logout-title" aria-describedby="profile-logout-description" tabindex="-1" @keydown="handleLogoutDialogKeydown">
        <span class="material-symbols-outlined profile-logout-icon" aria-hidden="true">logout</span>
        <h3 id="profile-logout-title">Log out?</h3>
        <p id="profile-logout-description">You will need to sign in again to access this workspace.</p>
        <p v-if="logoutError" class="profile-logout-error" role="alert">{{ logoutError }}</p>
        <div class="profile-logout-actions">
          <button class="ghost-button" type="button" :disabled="logoutPending" @click="cancelLogout">Cancel</button>
          <button ref="logoutConfirmButton" class="danger-button" type="button" :disabled="logoutPending" @click="confirmLogout">
            <span class="material-symbols-outlined" :class="{ spinning: logoutPending }">{{ logoutPending ?'progress_activity' : 'logout' }}</span>
            {{ logoutPending ?'Logging out' : 'Log out' }}
          </button>
        </div>
      </section>
    </div>
  </section>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '@/services/api'
import { getAuthProfile, getToken, removeToken, setAuthProfile } from '@/services/storage'
import { usePreferencesStore } from '@/stores/preferences'
import { DEFAULT_COORDINATOR_NICKNAME, MAX_COORDINATOR_NICKNAME_LENGTH, useWorkspaceStore } from '@/stores/workspace'

const route = useRoute()
const router = useRouter()
const workspace = useWorkspaceStore()
const preferencesStore = usePreferencesStore()
const menuItems = preferencesStore.menuItems
const notificationsEnabled = preferencesStore.notificationsEnabled
const autoSyncEnabled = preferencesStore.autoSyncEnabled
const focusMode = preferencesStore.focusMode
const bio = preferencesStore.bio

const sections = [
  { key: 'user', label: 'My account', icon: 'account_circle' },
  { key: 'menu', label: 'Menu', icon: 'segment' },
  { key: 'settings', label: 'Settings', icon: 'settings' }
]

const profile = reactive({
  userId: '',
  userName: '',
  nickName: '',
  avatar: '',
  email: '',
  phonenumber: '',
  sex: ''
})
const nickNameDraft = ref('')
const avatarInput = ref(null)
const avatarUploading = ref(false)
const profileSaving = ref(false)
const profileFeedback = ref(null)
const coordinatorNicknameDraft = ref(DEFAULT_COORDINATOR_NICKNAME)
const coordinatorSaving = ref(false)
const coordinatorFeedback = ref(null)
const bioDraft = ref('')
const bioSaving = ref(false)
const bioFeedback = ref(null)
const logoutDialogOpen = ref(false)
const logoutPending = ref(false)
const logoutError = ref('')
const logoutDialog = ref(null)
const logoutConfirmButton = ref(null)
let lastLogoutTrigger = null
let profileContextVersion = 0
let profileContextToken = ''

const activeSection = computed(() => {
  const raw = String(route.query.section || '').trim()
  return sections.some(item => item.key === raw) ? raw : 'settings'
})

const profileInitial = computed(() => {
  const source = nickNameDraft.value || profile.nickName || profile.userName || 'U'
  return source.slice(0, 1).toUpperCase()
})
const avatarUrl = computed(() => resolveAvatarUrl(profile.avatar))
const canSaveProfile = computed(() => {
  const nextName = nickNameDraft.value.trim()
  return Boolean(nextName) && nextName !== profile.nickName && !avatarUploading.value
})
const coordinatorNicknameLength = computed(() => [...coordinatorNicknameDraft.value.trim()].length)
const coordinatorNicknameError = computed(() => {
  const nickname = coordinatorNicknameDraft.value.trim()
  if (!nickname) return 'Enter an AI assistant name.'
  if (/[\u0000-\u001f\u007f-\u009f]/.test(nickname)) return 'Names cannot contain control characters, including line breaks or tabs.'
  if (coordinatorNicknameLength.value > MAX_COORDINATOR_NICKNAME_LENGTH) return `Use no more than ${MAX_COORDINATOR_NICKNAME_LENGTH} characters.`
  return ''
})
const coordinatorNicknamePreview = computed(() => coordinatorNicknameDraft.value.trim() || DEFAULT_COORDINATOR_NICKNAME)
const canSaveCoordinatorNickname = computed(() => (
  !coordinatorNicknameError.value &&
  coordinatorNicknameDraft.value.trim() !== workspace.state.coordinatorNickname &&
  !coordinatorSaving.value
))
const coordinatorIsDefault = computed(() => (
  coordinatorNicknameDraft.value.trim() === DEFAULT_COORDINATOR_NICKNAME &&
  workspace.state.coordinatorNickname === DEFAULT_COORDINATOR_NICKNAME
))
const canSaveBio = computed(() => bioDraft.value !== bio.value && !bioSaving.value)
const preferencesSaveStatus = computed(() => {
  const status = preferencesStore.state.syncStatus
  if (status === 'loading') return 'Loading account preferences...'
  if (status === 'saving') return 'Syncing account preferences...'
  if (status === 'error') return preferencesStore.state.syncError || 'Preferences could not be synced. Please retry.'
  if (status === 'empty') return 'No custom preferences yet. Changes will be synced automatically.'
  const updatedAt = preferencesStore.state.updatedAt
  if (!updatedAt) return 'Preferences will be automatically synced to the current account'
  return `Synced to your account · ${new Date(updatedAt).toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' })}`
})

function switchSection(section) {
  router.replace({ name: 'settings', query: { section } })
}

function setMenuEnabled(key, enabled) {
  preferencesStore.setMenuEnabled(key, enabled)
}

function moveMenuItem(key, direction) {
  preferencesStore.moveMenuItem(key, direction)
}

function setPreference(key, enabled) {
  preferencesStore.setPreference(key, enabled)
}

function clearBioDraft() {
  if (bioSaving.value) return
  bioDraft.value = ''
  bioFeedback.value = null
}

async function saveBio() {
  if (!canSaveBio.value || bioSaving.value) return
  bioSaving.value = true
  bioFeedback.value = null
  try {
    if (!await preferencesStore.setBio(bioDraft.value)) {
      throw new Error(preferencesStore.state.syncError || 'Account information could not be saved.')
    }
    bioDraft.value = bio.value
    bioFeedback.value = {
      type: 'success',
      text: bio.value ?'Profile has been saved to the current account.' : 'Profile has been cleared.'
    }
  } catch {
    bioFeedback.value = { type: 'error', text: preferencesStore.state.syncError || 'Your bio could not be saved. Please try again later.' }
  } finally {
    bioSaving.value = false
  }
}

async function loadProfile() {
  const response = await authApi.getProfile().catch(() => null) || await authApi.getInfo().catch(() => null)
  const user = response?.data || response?.user || {}
  if (!user?.userId || !getToken()) {
    throw new Error('Your account could not be verified. Please sign in again.')
  }
  profileContextVersion += 1
  profileContextToken = getToken()
  profile.userId = user.userId || ''
  profile.userName = user.userName || ''
  profile.nickName = user.nickName || ''
  profile.avatar = user.avatar || ''
  profile.email = user.email || ''
  profile.phonenumber = user.phonenumber || ''
  profile.sex = user.sex || ''
  nickNameDraft.value = profile.nickName
}

function openAvatarPicker() {
  if (!avatarUploading.value) avatarInput.value?.click()
}

async function handleAvatarChange(event) {
  const input = event.target
  const [file] = input?.files || []
  if (!file) return

  profileFeedback.value = null
  if (!file.type.startsWith('image/')) {
    profileFeedback.value = { type: 'error', text: 'Select an image file to upload.' }
    input.value = ''
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    profileFeedback.value = { type: 'error', text: 'The avatar picture cannot exceed 5 MB.' }
    input.value = ''
    return
  }

  avatarUploading.value = true
  const requestVersion = profileContextVersion
  const requestToken = profileContextToken || getToken()
  const requestUserId = String(profile.userId || '')
  try {
    const formData = new FormData()
    formData.append('avatarfile', file)
    const response = await authApi.uploadAvatar(formData)
    const avatar = response?.imgUrl || ''
    if (!avatar) throw new Error('The server did not return the avatar address.')
    if (!isCurrentProfileContext(requestUserId, requestToken, requestVersion)) return
    profile.avatar = avatar
    syncCachedProfile(requestUserId, requestToken, requestVersion)
    profileFeedback.value = { type: 'success', text: 'Avatar has been updated.' }
  } catch (error) {
    profileFeedback.value = { type: 'error', text: error?.message || 'Avatar upload failed. Please try again later.' }
  } finally {
    avatarUploading.value = false
    input.value = ''
  }
}

async function saveProfile() {
  const nickName = nickNameDraft.value.trim()
  if (!nickName || profileSaving.value) return

  profileSaving.value = true
  profileFeedback.value = null
  const requestVersion = profileContextVersion
  const requestToken = profileContextToken || getToken()
  const requestUserId = String(profile.userId || '')
  try {
    await authApi.updateProfile({
      nickName,
      email: profile.email,
      phonenumber: profile.phonenumber,
      sex: profile.sex
    })
    if (!isCurrentProfileContext(requestUserId, requestToken, requestVersion)) return
    profile.nickName = nickName
    syncCachedProfile(requestUserId, requestToken, requestVersion)
    profileFeedback.value = { type: 'success', text: 'Nickname saved.' }
  } catch (error) {
    profileFeedback.value = { type: 'error', text: error?.message || 'Nickname could not be saved. Please try again later.' }
  } finally {
    profileSaving.value = false
  }
}

async function saveCoordinatorNickname() {
  if (!canSaveCoordinatorNickname.value || coordinatorSaving.value) return
  coordinatorSaving.value = true
  coordinatorFeedback.value = null

  try {
    const savedNickname = await workspace.setCoordinatorNickname(coordinatorNicknameDraft.value)
    coordinatorNicknameDraft.value = savedNickname
    coordinatorFeedback.value = { type: 'success', text: 'AI assistant name saved and synced to your account.' }
  } catch (error) {
    coordinatorNicknameDraft.value = workspace.state.coordinatorNickname
    coordinatorFeedback.value = { type: 'error', text: error?.message || 'Name could not be saved. Your previous name has been restored.' }
  } finally {
    coordinatorSaving.value = false
  }
}

async function restoreCoordinatorNickname() {
  if (coordinatorSaving.value) return
  coordinatorNicknameDraft.value = DEFAULT_COORDINATOR_NICKNAME
  coordinatorFeedback.value = null

  if (workspace.state.coordinatorNickname === DEFAULT_COORDINATOR_NICKNAME) return
  await saveCoordinatorNickname()
}

function resolveAvatarUrl(value) {
  const avatar = String(value || '').trim()
  if (!avatar || /^(https?:|data:|blob:)/i.test(avatar)) return avatar
  const path = avatar.startsWith('/') ? avatar : `/${avatar}`
  return `${import.meta.env.VITE_API_BASE || '/dev-api'}${path}`
}

function isCurrentProfileContext(userId, token, version) {
  return Boolean(
    userId &&
    token &&
    version === profileContextVersion &&
    token === getToken() &&
    String(profile.userId || '') === String(userId)
  )
}

function syncCachedProfile(userId, token, version) {
  if (!isCurrentProfileContext(userId, token, version)) return false
  const current = getAuthProfile() || {}
  if (String(current.userId || '') !== String(userId)) return false
  setAuthProfile({
    ...current,
    userId: profile.userId || current.userId,
    userName: profile.userName,
    nickName: profile.nickName,
    avatar: profile.avatar
  })
  return true
}

async function requestLogout(trigger) {
  if (logoutPending.value) return
  logoutError.value = ''
  lastLogoutTrigger = trigger instanceof HTMLElement ? trigger : null
  logoutDialogOpen.value = true
  await nextTick()
  logoutConfirmButton.value?.focus()
}

async function cancelLogout() {
  if (logoutPending.value) return
  logoutError.value = ''
  logoutDialogOpen.value = false
  await nextTick()
  if (lastLogoutTrigger && document.contains(lastLogoutTrigger)) {
    lastLogoutTrigger.focus()
  }
  lastLogoutTrigger = null
}

function handleLogoutDialogKeydown(event) {
  if (event.key === 'Escape') {
    event.preventDefault()
    cancelLogout()
    return
  }
  if (event.key !== 'Tab') return

  const focusable = [...(logoutDialog.value?.querySelectorAll('button:not([disabled]), [href], input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])') || [])]
    .filter(element => element instanceof HTMLElement && !element.hasAttribute('hidden'))
  if (!focusable.length) {
    event.preventDefault()
    logoutDialog.value?.focus()
    return
  }

  const first = focusable[0]
  const last = focusable[focusable.length - 1]
  if (event.shiftKey && document.activeElement === first) {
    event.preventDefault()
    last.focus()
  } else if (!event.shiftKey && document.activeElement === last) {
    event.preventDefault()
    first.focus()
  }
}

async function confirmLogout() {
  if (logoutPending.value) return
  logoutPending.value = true
  logoutError.value = ''
  profileContextVersion += 1
  profileContextToken = ''
  try {
    await authApi.logout()
    workspace.clear()
    preferencesStore.clear()
    removeToken()
    await router.replace({ name: 'login' })
  } catch (error) {
    logoutError.value = error?.message || 'Logout failed. Please try again later.'
    try {
      await loadProfile()
    } catch {
      // Keep the dialog open so the user can retry or leave the page safely.
    }
  } finally {
    logoutPending.value = false
  }
}

onMounted(async () => {
  try {
    await loadProfile()
    await workspace.initialize()
    coordinatorNicknameDraft.value = workspace.state.coordinatorNickname
    await preferencesStore.initialize(profile.userId)
    bioDraft.value = bio.value
  } catch {
    removeToken()
    await router.replace({ name: 'login', query: { redirect: route.fullPath } })
  }
})
</script>

<style scoped>
.settings-header {
  margin-bottom: var(--space-lg);
}

.settings-shell {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  gap: var(--space-lg);
}

.settings-tabs {
  height: fit-content;
  display: grid;
  gap: var(--space-xs);
  padding: var(--space-sm);
}

.settings-tab {
  min-height: 48px;
  border: 0;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--on-surface-variant);
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  padding: 0 var(--space-sm);
  text-align: left;
  transition: background 160ms ease, color 160ms ease;
}

.settings-tab:hover {
  background: var(--surface-container);
  color: var(--primary);
}

.settings-tab.active {
  background: var(--surface-container);
  color: var(--primary);
  font-weight: 700;
}

.settings-content {
  min-width: 0;
}

.settings-panel {
  display: grid;
  gap: var(--space-lg);
}

.section-heading {
  display: flex;
  align-items: center;
  gap: var(--space-md);
}

.section-heading h3 {
  margin: 0 0 var(--space-xs);
  font-size: 28px;
  line-height: 36px;
}

.section-heading p {
  margin: 0;
  color: var(--on-surface-variant);
}

.profile-hero {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: var(--space-lg);
}

.profile-avatar-button {
  position: relative;
  width: 88px;
  height: 88px;
  display: grid;
  place-items: center;
  overflow: hidden;
  padding: 0;
  border: 1px solid var(--outline-variant);
  border-radius: 50%;
  background: var(--primary-container);
  color: var(--on-primary);
  cursor: pointer;
}

.profile-avatar-button:focus-visible {
  outline: 3px solid color-mix(in srgb, var(--primary) 55%, transparent);
  outline-offset: 3px;
}

.profile-avatar-button:disabled {
  cursor: wait;
}

.profile-avatar-button img,
.profile-avatar-fallback {
  width: 100%;
  height: 100%;
  display: grid;
  place-items: center;
}

.profile-avatar-button img {
  object-fit: cover;
}

.profile-avatar-fallback {
  font-size: 30px;
  font-weight: 700;
}

.profile-avatar-action {
  position: absolute;
  right: 0;
  bottom: 0;
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border: 2px solid var(--surface-container-lowest);
  border-radius: 50%;
  background: var(--on-surface);
  color: var(--surface-container-lowest);
}

.profile-avatar-action .material-symbols-outlined {
  font-size: 16px;
}

.section-kicker {
  display: block;
  margin-bottom: 4px;
  color: var(--primary);
  font-size: 13px;
  font-weight: 700;
  line-height: 18px;
}

.profile-hero h3 {
  margin: 0 0 4px;
  font-size: 24px;
  line-height: 32px;
}

.profile-hero p {
  margin: 0;
  color: var(--on-surface-variant);
}

.avatar-change-button {
  white-space: nowrap;
}

.profile-form-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(260px, 0.75fr);
  gap: var(--space-md);
}

.profile-field,
.profile-account-card {
  border-radius: var(--radius-lg);
  border: 1px solid var(--outline-variant);
  background: var(--surface-container-lowest);
  padding: var(--space-lg);
}

.profile-field {
  display: grid;
  gap: var(--space-xs);
}

.profile-field > span {
  color: var(--on-surface);
  font-size: 14px;
  font-weight: 700;
}

.profile-field small,
.profile-account-card small {
  color: var(--on-surface-variant);
  line-height: 20px;
}

.coordinator-name-section {
  display: grid;
  gap: var(--space-md);
  padding: var(--space-lg) 0;
  border-top: 1px solid var(--outline-variant);
  border-bottom: 1px solid var(--outline-variant);
}

.coordinator-name-section > header,
.coordinator-name-actions,
.coordinator-name-actions > div {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-md);
}

.coordinator-name-section h3 {
  margin: 3px 0 6px;
  color: var(--on-surface);
  font-size: 20px;
  line-height: 28px;
}

.coordinator-name-section header p,
.coordinator-name-actions > small {
  margin: 0;
  color: var(--on-surface-variant);
  font-size: 13px;
  line-height: 20px;
}

.coordinator-name-section > header > .material-symbols-outlined {
  flex: 0 0 auto;
  color: var(--primary);
  font-size: 28px;
}

.coordinator-name-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(280px, .8fr);
  gap: var(--space-md);
  align-items: stretch;
}

.coordinator-name-editor {
  display: grid;
  align-content: start;
  gap: 7px;
}

.coordinator-name-editor > label {
  color: var(--on-surface);
  font-size: 14px;
  font-weight: 700;
  line-height: 20px;
}

.coordinator-name-editor .control[aria-invalid="true"] {
  border-color: var(--error);
}

.coordinator-name-help {
  display: flex;
  justify-content: space-between;
  gap: var(--space-sm);
  color: var(--on-surface-variant);
}

.coordinator-name-help small {
  font-size: 12px;
  line-height: 18px;
}

.coordinator-name-help .error {
  color: var(--error);
}

.coordinator-name-preview {
  min-width: 0;
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: var(--space-sm);
  padding: var(--space-md);
  border: 1px solid var(--outline-variant);
  border-left: 3px solid var(--primary);
  border-radius: var(--radius-md);
  background: var(--surface-container-low);
}

.coordinator-name-preview > .material-symbols-outlined {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: var(--primary);
  color: var(--on-primary);
  font-size: 20px;
}

.coordinator-name-preview small,
.coordinator-name-preview strong,
.coordinator-name-preview p {
  display: block;
}

.coordinator-name-preview small {
  color: var(--on-surface-variant);
  font-size: 11px;
  line-height: 16px;
}

.coordinator-name-preview strong {
  margin-top: 1px;
  overflow-wrap: anywhere;
  color: var(--on-surface);
  font-size: 15px;
  line-height: 21px;
}

.coordinator-name-preview p {
  margin: 4px 0 0;
  color: var(--on-surface-variant);
  font-size: 12px;
  line-height: 18px;
}

.coordinator-name-actions {
  align-items: center;
}

.coordinator-name-actions > div {
  flex: 0 0 auto;
}

.coordinator-name-actions .profile-feedback {
  margin: 0;
}

.coordinator-name-actions button {
  white-space: nowrap;
}

.profile-bio-card {
  display: grid;
  gap: var(--space-md);
  padding-top: var(--space-lg);
  border-top: 1px solid var(--outline-variant);
}

.profile-bio-card header,
.profile-bio-actions,
.profile-bio-actions > div:last-child {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-md);
}

.profile-bio-card h3 {
  margin: 3px 0 6px;
  color: var(--on-surface);
  font-size: 20px;
  line-height: 28px;
}

.profile-bio-card header p,
.profile-bio-actions small {
  margin: 0;
  color: var(--on-surface-variant);
  font-size: 13px;
  line-height: 20px;
}

.profile-bio-card > header > .material-symbols-outlined {
  color: var(--secondary);
  font-size: 28px;
}

.profile-bio-field {
  display: grid;
  gap: 6px;
}

.profile-bio-field textarea {
  min-height: 132px;
  resize: vertical;
}

.profile-bio-field small {
  justify-self: end;
  color: var(--on-surface-variant);
  font-size: 12px;
  line-height: 16px;
}

.profile-bio-actions > div:first-child {
  min-width: 0;
}

.profile-bio-actions .profile-feedback {
  margin: 0;
}

.bio-save-button {
  width: auto;
  white-space: nowrap;
}

.profile-account-card {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-md);
}

.profile-account-card > .material-symbols-outlined {
  flex: 0 0 auto;
  color: var(--success);
}

.info-label {
  color: var(--on-surface-variant);
  font-size: 13px;
  line-height: 18px;
}

.profile-account-card strong {
  font-size: 18px;
  line-height: 28px;
}

.profile-actions {
  min-height: 40px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-md);
}

.profile-session-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-lg);
  padding: var(--space-md) var(--space-lg);
  border: 1px solid var(--outline-variant);
  border-radius: var(--radius-lg);
  background: var(--surface-container-low);
}

.profile-session-copy {
  min-width: 0;
  display: grid;
  gap: 2px;
}

.profile-session-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--success);
  font-size: 13px;
  font-weight: 700;
  line-height: 18px;
}

.profile-session-status > span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: currentColor;
}

.profile-session-copy strong {
  overflow: hidden;
  color: var(--on-surface);
  font-size: 16px;
  line-height: 24px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-session-copy small {
  color: var(--on-surface-variant);
  line-height: 20px;
}

.profile-logout-button {
  flex: 0 0 auto;
  white-space: nowrap;
}

.profile-logout-scrim {
  position: fixed;
  inset: 0;
  z-index: 110;
  display: grid;
  place-items: center;
  padding: var(--space-lg);
  background: rgba(13, 28, 46, 0.32);
}

.profile-logout-dialog {
  width: min(390px, 100%);
  display: grid;
  justify-items: center;
  gap: var(--space-sm);
  padding: var(--space-lg);
  border: 1px solid var(--outline-variant);
  border-radius: var(--radius-lg);
  background: var(--surface-container-lowest);
  box-shadow: 0 24px 58px rgba(13, 28, 46, 0.24);
  text-align: center;
}

.profile-logout-icon {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: var(--error-container);
  color: var(--error);
  font-size: 24px;
}

.profile-logout-dialog h3,
.profile-logout-dialog p {
  margin: 0;
}

.profile-logout-dialog h3 {
  color: var(--on-surface);
  font-size: 20px;
  line-height: 28px;
}

.profile-logout-dialog > p {
  color: var(--on-surface-variant);
  font-size: 14px;
  line-height: 22px;
}

.profile-logout-error {
  width: 100%;
  box-sizing: border-box;
  padding: var(--space-sm);
  border-radius: var(--radius-md);
  background: var(--error-container);
  color: var(--on-error-container) !important;
}

.profile-logout-actions {
  width: 100%;
  display: flex;
  justify-content: flex-end;
  gap: var(--space-sm);
  margin-top: var(--space-xs);
}

.profile-feedback {
  margin: 0;
  font-size: 14px;
  line-height: 20px;
}

.profile-feedback.success {
  color: var(--success);
}

.profile-feedback.error {
  color: var(--error);
}

.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
  clip-path: inset(50%);
}

.menu-list {
  display: grid;
  gap: var(--space-sm);
}

.menu-item {
  border-radius: var(--radius-lg);
  border: 1px solid var(--outline-variant);
  background: var(--surface-container-lowest);
  padding: var(--space-md) var(--space-lg);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-md);
}

.menu-item strong {
  display: block;
  margin-bottom: 4px;
}

.menu-item small {
  color: var(--on-surface-variant);
  line-height: 20px;
}

.menu-item input {
  width: 18px;
  height: 18px;
  accent-color: var(--primary);
}

.menu-item-actions,
.menu-order-actions {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
}

.menu-order-button {
  width: 34px;
  height: 34px;
  padding: 0;
}

.menu-order-button .material-symbols-outlined {
  font-size: 18px;
}

.menu-toggle {
  display: inline-flex;
  align-items: center;
}

.preferences-save-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  color: var(--success);
  font-size: 14px;
  font-weight: 700;
  line-height: 20px;
}

.preferences-save-status .material-symbols-outlined {
  font-size: 18px;
}

@media (max-width: 1180px) {
  .settings-shell {
    grid-template-columns: 1fr;
  }

  .settings-tabs {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .profile-form-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .settings-tabs {
    grid-template-columns: 1fr;
  }

  .section-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .profile-hero {
    grid-template-columns: auto minmax(0, 1fr);
  }

  .avatar-change-button {
    grid-column: 1 / -1;
    justify-self: start;
  }

  .profile-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .profile-session-card {
    align-items: flex-start;
    flex-direction: column;
  }

  .profile-actions .primary-button {
    justify-content: center;
  }

  .menu-item {
    align-items: flex-start;
  }

  .menu-item-actions {
    align-self: center;
  }

  .profile-bio-card header,
  .profile-bio-actions,
  .coordinator-name-section > header,
  .coordinator-name-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .profile-bio-actions > div:last-child,
  .coordinator-name-actions > div {
    width: 100%;
  }

  .profile-bio-actions button,
  .coordinator-name-actions button {
    flex: 1;
  }

  .coordinator-name-layout {
    grid-template-columns: 1fr;
  }
}
</style>
