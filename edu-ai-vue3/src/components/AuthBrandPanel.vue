<template>
  <header class="auth-topbar" aria-label="IntelliLearn Workspace">
    <RouterLink class="auth-brand" to="/login" aria-label="IntelliLearn Workspace">
      <span class="auth-brand-mark">
        <img :src="brandLogo" alt="" aria-hidden="true" />
      </span>
      <span class="auth-brand-copy">
        <strong>IntelliLearn</strong>
        <small>Learning workspace</small>
      </span>
    </RouterLink>

    <p class="auth-switch">
      <span>{{ isRegister ?'Already have an account?' : 'New here?' }}</span>
      <RouterLink :to="{ name: isRegister ?'login' : 'register' }">
        {{ isRegister ?'Sign in' : 'Create account' }}
      </RouterLink>
    </p>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import brandLogo from '@/assets/brand/intellilearn-logo.svg'

const props = defineProps({
  mode: {
    type: String,
    default: 'login'
  }
})

const isRegister = computed(() => props.mode === 'register')
</script>
