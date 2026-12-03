<template>
  <main class="auth-page register-page" :class="{ 'is-submitting': loading, 'has-error': Boolean(error) }">
    <LoginKnowledgeScene mode="register" />

    <div class="auth-shell">
      <AuthBrandPanel mode="register" />

      <div class="auth-main-grid">
        <AuthVisualStage mode="register" />

        <section class="auth-form-panel" aria-labelledby="register-title">
        <div class="auth-form-content">
          <header class="auth-form-head">
            <span class="auth-kicker">{{ $t('Start your learning space') }}</span>
            <h1 id="register-title">{{ $t('Create account') }}</h1>
            <p>{{ $t('Keep your resources, tasks, and practice history in one place.') }}</p>
          </header>

          <div v-if="error" id="register-error" class="register-alert" role="alert" aria-live="polite">
            <span class="material-symbols-outlined" aria-hidden="true">error</span>
            <span>{{ error }}</span>
          </div>

          <form class="register-form" @submit.prevent="submit">
            <label class="field">
              <span>{{ $t('Username') }}</span>
              <input
                v-model.trim="form.username"
                class="control standalone-control"
                required
                autocomplete="username"
                :placeholder="$t('Choose a username')"
                :aria-describedby="error ?'register-error' : undefined"
                :aria-invalid="Boolean(error)"
              />
            </label>

            <label class="field">
              <span>{{ $t('Password') }}</span>
              <div class="input-with-icon password-control">
                <input v-model="form.password" class="control" required :type="showPassword ?'text' : 'password'" autocomplete="new-password" :placeholder="$t('Create a password')" :aria-describedby="error ?'register-error' : undefined" :aria-invalid="Boolean(error)" />
                <button class="password-toggle" type="button" :aria-label="showPassword ?$t('Hide password') : $t('Show password')" @click="showPassword = !showPassword">
                  <span class="material-symbols-outlined" aria-hidden="true">{{ showPassword ?'visibility_off' : 'visibility' }}</span>
                </button>
              </div>
            </label>

            <label class="field">
              <span>{{ $t('Confirm password') }}</span>
              <div class="input-with-icon password-control">
                <input v-model="form.confirmPassword" class="control" required :type="showConfirmPassword ?'text' : 'password'" autocomplete="new-password" :placeholder="$t('Enter password again')" :aria-describedby="error ?'register-error' : undefined" :aria-invalid="Boolean(error)" />
                <button class="password-toggle" type="button" :aria-label="showConfirmPassword ?$t('Hide confirmation password') : $t('Show confirmation password')" @click="showConfirmPassword = !showConfirmPassword">
                  <span class="material-symbols-outlined" aria-hidden="true">{{ showConfirmPassword ?'visibility_off' : 'visibility' }}</span>
                </button>
              </div>
            </label>

            <label v-if="captchaEnabled" class="field">
              <span>{{ $t('Verification code') }}</span>
              <div class="captcha-row">
                <button class="captcha-box" type="button" :title="$t('Refresh verification code')" :aria-label="$t('Refresh verification code')" @click="loadCaptcha">
                  <img v-if="captchaImg" :src="captchaImg" :alt="$t('Verification code')" />
                  <span v-else class="material-symbols-outlined" aria-hidden="true">refresh</span>
                </button>
                <input v-model.trim="form.code" class="control captcha-input" required autocomplete="one-time-code" inputmode="numeric" :placeholder="$t('Enter verification code')" :aria-describedby="error ?'register-error' : undefined" :aria-invalid="Boolean(error)" />
              </div>
            </label>

            <button class="primary-button auth-submit register-submit" type="submit" :disabled="loading">
              <span v-if="loading" class="material-symbols-outlined spin" aria-hidden="true">progress_activity</span>
              <span v-else class="material-symbols-outlined" aria-hidden="true">how_to_reg</span>
              {{ loading ?$t('Registering') : $t('Create account') }}
            </button>
          </form>
        </div>
        </section>
      </div>
    </div>
  </main>
</template>

<script setup>
import { t } from '@/locales'
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '@/services/api'
import AuthBrandPanel from '@/components/AuthBrandPanel.vue'
import AuthVisualStage from '@/components/AuthVisualStage.vue'
import LoginKnowledgeScene from '@/components/LoginKnowledgeScene.vue'

const router = useRouter()
const loading = ref(false)
const error = ref('')
const showPassword = ref(false)
const showConfirmPassword = ref(false)
const captchaImg = ref('')
const captchaEnabled = ref(true)
const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  code: '',
  uuid: ''
})

async function loadCaptcha() {
  try {
    const res = await authApi.captcha()
    captchaEnabled.value = res.captchaEnabled !== false
    form.uuid = res.uuid || ''
    captchaImg.value = res.img ?`data:image/gif;base64,${res.img}` : ''
  } catch {
    captchaEnabled.value = false
  }
}

async function submit() {
  error.value = ''

  if (form.password !== form.confirmPassword) {
    error.value = t("The passwords do not match.")
    return
  }

  loading.value = true
  try {
    await authApi.register({
      username: form.username,
      password: form.password,
      code: form.code,
      uuid: form.uuid
    })

    router.replace({
      name: 'login',
      query: {
        registered: '1',
        username: form.username
      }
    })
  } catch (e) {
    error.value = e.message || t("Registration failed. Please try again later.")
    if (captchaEnabled.value) await loadCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(loadCaptcha)
</script>
