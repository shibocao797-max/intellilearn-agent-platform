<template>
  <section class="transfer-page">
    <div class="transfer-shell panel">
      <div class="transfer-head">
        <div>
          <p class="transfer-kicker">{{ $t('Workspace migration') }}</p>
          <h1>{{ $t('Workspace migration') }}</h1>
          <p class="transfer-copy">
            {{ $t('Import a workspace into your signed-in account. Paste JSON exported from your previous workspace to transfer it.') }}
          </p>
        </div>
        <div class="transfer-origin">
          <span>{{ $t('Current address') }}</span>
          <strong>{{ currentOrigin }}</strong>
        </div>
      </div>

      <div class="transfer-actions">
        <button class="primary-button transfer-button" type="button" @click="loadCurrentWorkspace">
          {{ $t('Load current workspace') }}
        </button>
        <button class="ghost-button transfer-button" type="button" @click="copyWorkspace">
          {{ $t('Copy content') }}
        </button>
        <button class="ghost-button transfer-button" type="button" @click="importWorkspace">
          {{ $t('Import workspace') }}
        </button>
        <button class="ghost-button transfer-button" type="button" @click="openChat">
          {{ $t('Return to chat') }}
        </button>
      </div>

      <label class="field transfer-field">
        <span>{{ $t('Workspace JSON') }}</span>
        <textarea
          v-model="workspacePayload"
          class="transfer-textarea"
          spellcheck="false"
          :placeholder="$t('Load the current workspace or paste workspace JSON exported from a previous address.')"
        ></textarea>
      </label>

      <div class="transfer-status" :class="{ error: statusTone === 'error', success: statusTone === 'success' }">
        {{ statusText }}
      </div>

      <div class="transfer-notes">
        <p>{{ $t('Includes project groups, names, session aliases, and your current selection.') }}</p>
        <p>{{ $t('Missing sessions are not restored. Import updates this account\'s workspace without changing your sign-in status.') }}</p>
      </div>
    </div>
  </section>
</template>

<script setup>
import { t } from '@/locales'
import { computed, ref } from 'vue'
import { authApi, eduApi } from '@/services/api'
import { getToken, setAuthProfile } from '@/services/storage'

const ACCOUNT_STORAGE_KEY_PREFIX = 'eduai-workspace-v2'

const workspacePayload = ref('')
const statusText = ref(t("Ready. Load the current workspace or paste previously exported workspace JSON."))
const statusTone = ref('neutral')
const currentOrigin = computed(() => window.location.origin)

async function loadCurrentWorkspace() {
  const token = getToken()
  if (!token) {
    workspacePayload.value = ''
    statusTone.value = 'error'
    statusText.value = t("Sign in to load your workspace. You can also paste previously exported JSON below.")
    return
  }
  const account = await resolveCurrentAccount()
  if (!account || account.token !== getToken()) {
    statusTone.value = 'error'
    statusText.value = t("Your account could not be verified. Sign in again before loading the workspace.")
    return
  }

  const raw = localStorage.getItem(storageKeyForUser(account.userId)) || ''
  workspacePayload.value = raw
  statusTone.value = raw ?'success' : 'neutral'
  statusText.value = raw
    ?t("Loaded this account's local workspace cache ({0} characters).", [raw.length])
    : t("There is no local workspace cache for the current account.")
}

async function copyWorkspace() {
  if (!workspacePayload.value) {
    statusTone.value = 'error'
    statusText.value = t("No workspace content to copy.")
    return
  }

  try {
    await navigator.clipboard.writeText(workspacePayload.value)
    statusTone.value = 'success'
    statusText.value = t("Copied to clipboard.")
  } catch {
    statusTone.value = 'error'
    statusText.value = t("Copy failed. Select the text and copy it manually.")
  }
}

async function importWorkspace() {
  const raw = workspacePayload.value.trim()
  if (!raw) {
    statusTone.value = 'error'
    statusText.value = t("Paste workspace JSON first.")
    return
  }

  try {
    const parsed = JSON.parse(raw)
    if (!Array.isArray(parsed?.projects)) {
      throw new Error(t("The projects array is missing"))
    }

    const account = await resolveCurrentAccount()
    const requestToken = getToken()
    if (!account || account.token !== requestToken) {
      statusTone.value = 'error'
      statusText.value = t("Sign in to the destination account, then import the workspace again.")
      return
    }

    await eduApi.saveWorkspace(parsed)
    if (getToken() !== requestToken) {
      statusTone.value = 'error'
      statusText.value = t("The signed-in account changed. The import result was not saved to the local cache.")
      return
    }
    localStorage.setItem(storageKeyForUser(account.userId), JSON.stringify(parsed))
    statusTone.value = 'success'
    statusText.value = t("Workspace imported and synced to your account. Return to chat and refresh to see it.")
  } catch (error) {
    statusTone.value = 'error'
    statusText.value = t("Import failed: {0}", [error?.message || t('Invalid JSON format')])
  }
}

async function resolveCurrentAccount() {
  const tokenAtStart = getToken()
  if (!tokenAtStart) return ''
  const info = await authApi.getInfo().catch(() => null)
  if (!info || tokenAtStart !== getToken() || !info.user?.userId) return ''

  setAuthProfile({
    userId: info.user.userId,
    userName: info.user.userName || '',
    nickName: info.user.nickName || '',
    avatar: info.user.avatar || '',
    roles: Array.isArray(info.roles) ? info.roles : [],
    userType: info.userType || ''
  })
  return { userId: String(info.user.userId), token: tokenAtStart }
}

function storageKeyForUser(userId) {
  return `${ACCOUNT_STORAGE_KEY_PREFIX}:${userId}`
}

function openChat() {
  window.location.href = '/chat'
}
</script>

<style scoped>
.transfer-page {
  min-height: 100vh;
  padding: clamp(24px, 5vw, 56px);
  display: grid;
  place-items: center;
  background:
    radial-gradient(circle at top left, rgba(109, 40, 217, 0.12), transparent 32%),
    linear-gradient(180deg, #f7f8ff 0%, #eef2ff 100%);
}

.transfer-shell {
  width: min(960px, 100%);
  padding: clamp(24px, 4vw, 40px);
  display: grid;
  gap: 24px;
}

.transfer-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}

.transfer-kicker {
  margin: 0 0 8px;
  color: var(--primary);
  font-family: "JetBrains Mono", monospace;
  font-size: 12px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.transfer-head h1 {
  margin: 0 0 10px;
  font-size: clamp(32px, 5vw, 46px);
  line-height: 1.05;
}

.transfer-copy {
  max-width: 640px;
  margin: 0;
  color: var(--on-surface-variant);
  font-size: 16px;
  line-height: 26px;
}

.transfer-copy code {
  padding: 2px 6px;
  border-radius: 8px;
  background: rgba(109, 40, 217, 0.08);
  color: var(--primary);
}

.transfer-origin {
  min-width: 220px;
  padding: 16px 18px;
  border-radius: 18px;
  border: 1px solid var(--outline-variant);
  background: var(--surface-container-low);
  display: grid;
  gap: 6px;
}

.transfer-origin span {
  color: var(--on-surface-variant);
  font-size: 12px;
  line-height: 18px;
  font-weight: 700;
}

.transfer-origin strong {
  font-size: 14px;
  line-height: 22px;
  word-break: break-all;
}

.transfer-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.transfer-button {
  width: auto;
  min-width: 148px;
}

.transfer-field {
  gap: 10px;
}

.transfer-textarea {
  min-height: 320px;
  width: 100%;
  border: 1px solid var(--outline-variant);
  border-radius: 18px;
  background: #ffffff;
  padding: 16px 18px;
  color: var(--on-surface);
  font-family: "JetBrains Mono", monospace;
  font-size: 13px;
  line-height: 20px;
  resize: vertical;
  outline: none;
}

.transfer-textarea:focus {
  border-color: var(--primary);
  box-shadow: 0 0 0 2px rgba(0, 40, 142, 0.1);
}

.transfer-status {
  padding: 14px 16px;
  border-radius: 16px;
  border: 1px solid var(--outline-variant);
  background: var(--surface-container-low);
  color: var(--on-surface-variant);
  font-size: 14px;
  line-height: 22px;
  font-weight: 600;
}

.transfer-status.success {
  border-color: rgba(22, 163, 74, 0.18);
  background: rgba(220, 252, 231, 0.72);
  color: #166534;
}

.transfer-status.error {
  border-color: rgba(220, 38, 38, 0.18);
  background: rgba(254, 226, 226, 0.78);
  color: #991b1b;
}

.transfer-notes {
  display: grid;
  gap: 8px;
  color: var(--on-surface-variant);
  font-size: 14px;
  line-height: 22px;
}

.transfer-notes p {
  margin: 0;
}

@media (max-width: 860px) {
  .transfer-head {
    flex-direction: column;
  }

  .transfer-origin {
    min-width: 0;
    width: 100%;
  }
}
</style>
