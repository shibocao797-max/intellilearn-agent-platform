<template>
  <section class="quiz-home" aria-labelledby="quiz-home-title">
    <h2 id="quiz-home-title" class="sr-only">{{ $t('Quiz Home Page') }}</h2>

    <div v-if="loading" class="home-loading" aria-busy="true" aria-live="polite">
      <span class="home-skeleton primary-skeleton"></span>
      <div class="secondary-skeletons">
        <span class="home-skeleton"></span>
        <span class="home-skeleton"></span>
      </div>
    </div>

    <div v-else class="home-layout">
      <article v-if="activeSession" class="home-primary-card continue-session" :aria-label="$t('Continue unfinished exercises')">
        <div class="primary-content">
          <span class="action-icon material-symbols-outlined" aria-hidden="true">resume</span>
          <div>
            <p class="action-label">{{ $t('Resume your last session') }}</p>
            <h3>{{ $t('Pick up where you left off') }}</h3>
            <ul class="session-facts" :aria-label="$t('Practice status of this round')">
              <li>
                <span class="material-symbols-outlined" aria-hidden="true">folder_open</span>
                {{ $t('Source:') }} {{ sourceLabel(activeSession.source) }}
              </li>
              <li>
                <span class="material-symbols-outlined" aria-hidden="true">format_list_numbered</span>
                {{ $t('Current question:') }} {{ sessionPosition }}
              </li>
              <li>
                <span class="material-symbols-outlined" aria-hidden="true">task_alt</span>
                {{ $t('Submitted') }} {{ submittedCount }} / {{ totalCount }} {{ $t('questions') }}
              </li>
              <li v-if="startedText">
                <span class="material-symbols-outlined" aria-hidden="true">schedule</span>
                {{ startedText }}
              </li>
            </ul>
          </div>
        </div>
        <div class="home-primary-actions">
          <button class="primary-button home-primary" type="button" @click="$emit('resume')">
            {{ $t('Resume practice') }}
            <span class="material-symbols-outlined" aria-hidden="true">arrow_forward</span>
          </button>
          <button class="ghost-button home-primary" type="button" @click="$emit('new-round', { source: $t('BANK') })">
            {{ $t('Start new practice') }}
            <span class="material-symbols-outlined" aria-hidden="true">restart_alt</span>
          </button>
        </div>
      </article>

      <article v-else class="home-primary-card quick-start-card">
        <div class="primary-content">
          <span class="action-icon material-symbols-outlined" aria-hidden="true">play_circle</span>
          <div>
            <p class="action-label">{{ $t('Quick start') }}</p>
            <h3>{{ $t('Start a 10-question session') }}</h3>
            <p class="card-description">{{ $t('Practice questions from the bank, then review your results.') }}</p>
            <ul class="quick-start-facts" :aria-label="$t('Practice arrangement for this round')">
              <li><span class="material-symbols-outlined" aria-hidden="true">format_list_numbered</span>{{ $t('10 questions') }}</li>
              <li><span class="material-symbols-outlined" aria-hidden="true">save</span>{{ $t('Answers automatically saved') }}</li>
              <li><span class="material-symbols-outlined" aria-hidden="true">flag</span>{{ $t('Flag questions for later') }}</li>
            </ul>
            <p v-if="bankTotal > 0" class="primary-stat"><strong>{{ bankTotal }}</strong> {{ $t('questions available') }}</p>
            <p v-else-if="bankTotal === 0" class="inline-state">{{ $t('No questions available yet.') }}</p>
            <p v-else-if="summary.bankError" class="inline-state error-state">{{ $t('Question count unavailable.') }}</p>
            <p v-else class="inline-state">{{ $t('Question count unavailable') }}</p>
          </div>
        </div>
        <button class="primary-button home-primary" type="button" :disabled="starting || bankTotal === 0 || Boolean(error)" @click="$emit('quick-start')">
          {{ starting ?$t('Creating') : $t("Start practice") }}
          <span class="material-symbols-outlined" aria-hidden="true">arrow_forward</span>
        </button>
      </article>

      <div class="secondary-actions">
        <article class="home-secondary-card">
          <div class="secondary-heading">
            <span class="quiet-icon material-symbols-outlined" aria-hidden="true">library_books</span>
            <div>
              <p class="action-label">{{ $t('Choose your own topic') }}</p>
              <h3>{{ $t('Start from the question bank') }}</h3>
            </div>
          </div>
          <p class="secondary-copy">{{ $t('Filter by topic, difficulty, and question type.') }}</p>
          <p v-if="bankTotal > 0" class="secondary-stat"><strong>{{ bankTotal }}</strong><span>{{ $t('questions available') }}</span></p>
          <p v-else-if="bankTotal === 0" class="inline-state">{{ $t('No questions available yet.') }}</p>
          <p v-else-if="summary.bankError" class="inline-state error-state">{{ $t('Question count unavailable.') }}</p>
          <p v-else class="inline-state">{{ $t('Question count unavailable') }}</p>
          <button class="text-action" type="button" @click="$emit('open-bank')">
            {{ $t('Browse question bank') }} <span class="material-symbols-outlined" aria-hidden="true">arrow_forward</span>
          </button>
        </article>

        <article class="home-secondary-card">
          <div class="secondary-heading">
            <span class="quiet-icon material-symbols-outlined" aria-hidden="true">history_edu</span>
            <div>
              <p class="action-label">{{ $t('Review mistakes') }}</p>
              <h3>{{ $t('Review incorrect answers') }}</h3>
            </div>
          </div>
          <p class="secondary-copy">{{ $t('Revisit recent incorrect answers and update your progress.') }}</p>
          <p v-if="wrongTotal > 0" class="secondary-stat"><strong>{{ wrongTotal }}</strong><span>{{ $t('questions to review') }}</span></p>
          <p v-else-if="wrongTotal === 0" class="inline-state">{{ $t('No questions to review.') }}</p>
          <p v-else-if="summary.wrongError" class="inline-state error-state">{{ $t('Review count unavailable.') }}</p>
          <p v-else class="inline-state">{{ $t('Review count unavailable') }}</p>
          <button class="text-action" type="button" @click="$emit('open-wrong')">
            {{ $t('View mistakes') }} <span class="material-symbols-outlined" aria-hidden="true">arrow_forward</span>
          </button>
        </article>
      </div>

      <section class="learning-summary" aria-labelledby="learning-summary-title">
        <div class="summary-intro">
          <p class="action-label">{{ $t('Practice history') }}</p>
          <h3 id="learning-summary-title">{{ hasStudyRecord ?$t("Learning overview") : $t('No practice history yet') }}</h3>
          <p v-if="hasStudyRecord">{{ $t('The accuracy rate only counts objective questions that have been automatically scored.') }}</p>
          <p v-else-if="summary.statsError" class="error-state">{{ $t('Practice statistics could not be loaded.') }}</p>
          <p v-else>{{ $t('Your results will appear after your first submitted answer.') }}</p>
        </div>

        <div class="summary-metrics" :aria-label="$t('Accumulated practice data')">
          <div class="summary-metric">
            <span>{{ $t('Objective questions answered') }}</span>
            <strong>{{ statsAvailable ? objectiveAnsweredCount : '--' }}</strong><small v-if="statsAvailable">{{ $t('questions') }}</small>
          </div>
          <div class="summary-metric">
            <span>{{ $t('Objective accuracy') }}</span>
            <strong>{{ statsAvailable && objectiveAnsweredCount > 0 && objectiveCorrectRate !== null ?`${objectiveCorrectRate}%` : '--' }}</strong>
          </div>
          <div class="summary-metric">
            <span>{{ $t('Awaiting review') }}</span>
            <strong>{{ statsAvailable ? pendingReviewCount : '--' }}</strong><small v-if="statsAvailable">{{ $t('questions') }}</small>
          </div>
        </div>
      </section>
    </div>

    <p v-if="error" class="panel-error" role="alert">
      <span class="material-symbols-outlined" aria-hidden="true">error</span>
      {{ error }}
      <button type="button" @click="$emit('retry')">{{ $t('Retry') }}</button>
    </p>
  </section>
</template>

<script setup>
import { t } from '@/locales'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({
  activeSession: { type: Object, default: null },
  summary: { type: Object, default: () => ({}) },
  loading: Boolean,
  starting: Boolean,
  error: { type: String, default: '' }
})

defineEmits(['resume', 'new-round', 'quick-start', 'open-bank', 'open-wrong', 'retry'])

const bankTotal = computed(() => validTotal(props.summary?.bankTotal))
const wrongTotal = computed(() => validTotal(props.summary?.wrongTotal))
const objectiveAnsweredCount = computed(() => validTotal(props.summary?.objectiveAnsweredCount) ?? 0)
const objectiveCorrectRate = computed(() => validRate(props.summary?.objectiveCorrectRate))
const pendingReviewCount = computed(() => validTotal(props.summary?.pendingReviewCount) ?? 0)
const statsAvailable = computed(() => !props.summary?.statsError && validTotal(props.summary?.objectiveAnsweredCount) !== null && validTotal(props.summary?.pendingReviewCount) !== null)
const hasStudyRecord = computed(() => statsAvailable.value && (objectiveAnsweredCount.value > 0 || pendingReviewCount.value > 0))
const totalCount = computed(() => validTotal(props.activeSession?.totalCount) ?? props.activeSession?.items?.length ?? 0)
const submittedCount = computed(() => Math.min(validTotal(props.activeSession?.submittedCount) ?? 0, totalCount.value))
const sessionPosition = computed(() => {
  const raw = Number(props.activeSession?.currentPosition)
  const position = Number.isFinite(raw) && raw > 0 ? Math.floor(raw) : 1
  return totalCount.value > 0 ? Math.min(position, totalCount.value) : position
})
const currentTime = ref(Date.now())
const startedText = computed(() => startedAtLabel(props.activeSession?.startedAt, currentTime.value))
let currentTimeTimer = 0

onMounted(() => {
  currentTimeTimer = window.setInterval(() => { currentTime.value = Date.now() }, 60000)
})

onBeforeUnmount(() => {
  window.clearInterval(currentTimeTimer)
})

function validTotal(value) {
  const total = Number(value)
  return Number.isFinite(total) && total >= 0 ? total : null
}

function validRate(value) {
  if (value === null || value === undefined || value === '') return null
  const rate = Number(value)
  return Number.isFinite(rate) && rate >= 0 && rate <= 100 ? rate : null
}

function sourceLabel(value) {
  return ({ BANK: t("Question bank"), WRONG: t("Mistake review"), AI_CHAT: t("AI chat") })[String(value || '').toUpperCase()] || t("Practice session")
}

function startedAtLabel(value, now) {
  if (!value) return ''
  const time = new Date(value).getTime()
  if (!Number.isFinite(time)) return ''
  const minutes = Math.max(0, Math.floor((now - time) / 60000))
  if (minutes < 1) return t("Just started")
  if (minutes < 60) return t('Started {0} minutes ago', [minutes])
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return t('Started {0} hours ago', [hours])
  const days = Math.floor(hours / 24)
  return t('Started {0} days ago', [days])
}
</script>

<style scoped>
.quiz-home { width: min(100%, 1360px); display: grid; gap: 20px; }
.home-layout, .home-loading { display: grid; grid-template-columns: minmax(0, 1fr); gap: 20px; }
.home-primary-card, .home-secondary-card { border: 1px solid var(--outline-variant); border-radius: var(--radius-lg); background: var(--surface-container-lowest); box-shadow: var(--shadow-soft); }
.home-primary-card { min-height: 244px; display: grid; grid-template-columns: minmax(0, 1fr) auto; align-items: center; gap: 32px; padding: 30px 34px; border-color: color-mix(in srgb, var(--primary) 25%, var(--outline-variant)); }
.continue-session { background: linear-gradient(135deg, color-mix(in srgb, var(--primary-fixed) 62%, var(--surface-container-lowest)), var(--surface-container-lowest) 72%); }
.primary-content { display: flex; align-items: flex-start; gap: 16px; }
.action-icon, .quiet-icon { width: 42px; height: 42px; flex: 0 0 42px; display: grid; place-items: center; border-radius: 12px; font-size: 23px; }
.action-icon { color: var(--on-primary); background: var(--primary); }
.quiet-icon { color: var(--primary); background: var(--primary-fixed); }
.action-label { margin: 0 0 5px; color: var(--primary); font-size: 12px; font-weight: 800; line-height: 18px; }
.home-primary-card h3, .home-secondary-card h3 { margin: 0; color: var(--on-surface); font-size: 22px; line-height: 29px; }
.card-description, .secondary-copy { margin: 8px 0 0; color: var(--on-surface-variant); font-size: 14px; line-height: 22px; }
.card-description { max-width: 660px; }
.quick-start-facts { display: flex; flex-wrap: wrap; align-items: center; margin: 16px 0 0; padding: 0; color: var(--on-surface-variant); font-size: 13px; line-height: 20px; list-style: none; }
.quick-start-facts li { display: inline-flex; align-items: center; gap: 5px; }
.quick-start-facts li + li { margin-left: 16px; padding-left: 16px; border-left: 1px solid var(--outline-variant); }
.quick-start-facts .material-symbols-outlined { color: var(--primary); font-size: 17px; }
.session-facts { display: flex; flex-wrap: wrap; gap: 8px 16px; margin: 15px 0 0; padding: 0; color: var(--on-surface-variant); font-size: 13px; line-height: 20px; list-style: none; }
.session-facts li { display: inline-flex; align-items: center; gap: 5px; }
.session-facts .material-symbols-outlined { color: var(--primary); font-size: 17px; }
.primary-stat, .secondary-stat { display: inline-flex; align-items: baseline; gap: 5px; margin: 15px 0 0; color: var(--on-surface-variant); font-size: 13px; line-height: 20px; }
.primary-stat strong, .secondary-stat strong { color: var(--primary); font-size: 22px; line-height: 26px; }
.inline-state { margin: 15px 0 0; color: var(--on-surface-variant); font-size: 13px; line-height: 20px; }
.error-state { color: var(--error); }
.home-primary-actions { display: grid; align-self: center; gap: 8px; }
.home-primary { width: max-content; min-height: 44px; align-self: center; display: inline-flex; align-items: center; justify-content: center; gap: 8px; padding: 0 16px; box-shadow: 0 8px 18px rgba(30, 64, 175, .16); }
.home-primary.primary-button { background: var(--primary); }
.home-primary:active, .text-action:active { transform: translateY(1px); }
.secondary-actions, .secondary-skeletons { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px; }
.home-secondary-card { min-height: 178px; display: flex; flex-direction: column; padding: 24px; }
.secondary-heading { display: flex; align-items: center; gap: 12px; }
.secondary-heading .action-label { margin-bottom: 2px; }
.home-secondary-card h3 { font-size: 17px; line-height: 23px; }
.secondary-copy { margin-top: 10px; }
.home-secondary-card .secondary-stat, .home-secondary-card .inline-state { margin-top: 10px; }
.home-secondary-card .secondary-stat strong { font-size: 19px; line-height: 22px; }
.text-action { width: max-content; min-height: 44px; display: inline-flex; align-items: center; gap: 4px; margin-top: auto; border: 0; padding: 0 2px; color: var(--primary); background: transparent; font: inherit; font-size: 14px; font-weight: 800; white-space: nowrap; cursor: pointer; }
.text-action:hover { text-decoration: underline; }
.text-action .material-symbols-outlined { font-size: 18px; }
.learning-summary { display: grid; grid-template-columns: minmax(0, .8fr) minmax(0, 1.2fr); align-items: center; gap: 32px; min-height: 118px; padding: 24px 34px; border-top: 1px solid var(--outline-variant); border-bottom: 1px solid var(--outline-variant); background: color-mix(in srgb, var(--surface-container-low) 74%, var(--surface-container-lowest)); }
.summary-intro h3, .summary-intro p { margin: 0; }
.summary-intro h3 { color: var(--on-surface); font-size: 18px; line-height: 25px; }
.summary-intro p:not(.action-label) { margin-top: 6px; color: var(--on-surface-variant); font-size: 13px; line-height: 20px; }
.summary-intro .error-state { color: var(--error); }
.summary-metrics { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); }
.summary-metric { min-width: 0; padding: 4px 24px; border-left: 1px solid var(--outline-variant); }
.summary-metric:first-child { border-left: 0; }
.summary-metric span, .summary-metric small { color: var(--on-surface-variant); font-size: 13px; line-height: 20px; }
.summary-metric span { display: block; margin-bottom: 5px; }
.summary-metric strong { color: var(--primary); font-size: 26px; line-height: 32px; }
.summary-metric small { margin-left: 4px; }
.home-loading { min-height: 244px; }
.home-skeleton { display: block; min-height: 178px; border: 1px solid var(--outline-variant); border-radius: var(--radius-lg); background: linear-gradient(90deg, var(--surface-container-low) 0%, var(--surface-container-high) 44%, var(--surface-container-low) 100%); background-size: 240% 100%; animation: home-shimmer 1.3s ease-in-out infinite; }
.primary-skeleton { min-height: 244px; }
@keyframes home-shimmer { from { background-position: 100% 0; } to { background-position: -100% 0; } }
.panel-error { display: inline-flex; align-items: center; flex-wrap: wrap; gap: 8px; margin: 0; color: var(--error); font-size: 14px; line-height: 20px; }
.panel-error .material-symbols-outlined { font-size: 19px; }
.panel-error button { border: 0; padding: 0; color: inherit; background: transparent; font: inherit; font-weight: 800; text-decoration: underline; cursor: pointer; }
.home-primary:focus-visible, .text-action:focus-visible, .panel-error button:focus-visible { outline: 2px solid var(--primary); outline-offset: 3px; }
@media (max-width: 860px) { .home-primary-card { grid-template-columns: 1fr; min-height: 0; gap: 20px; }.home-primary { align-self: start; }.secondary-actions, .secondary-skeletons { grid-template-columns: 1fr; }.home-secondary-card { min-height: 0; }.learning-summary { grid-template-columns: 1fr; gap: 20px; }.summary-metrics { max-width: 620px; }.primary-skeleton { min-height: 220px; } }
@media (max-width: 520px) { .quiz-home { gap: 16px; }.home-layout, .home-loading, .secondary-actions, .secondary-skeletons { gap: 16px; }.home-primary-card { padding: 20px; }.primary-content { gap: 12px; }.action-icon { width: 38px; height: 38px; flex-basis: 38px; font-size: 21px; }.home-primary-card h3 { font-size: 20px; line-height: 27px; }.session-facts { display: grid; gap: 7px; }.quick-start-facts { display: grid; gap: 7px; }.quick-start-facts li + li { margin-left: 0; padding-left: 0; border-left: 0; }.home-primary { width: 100%; justify-content: center; }.home-secondary-card { padding: 18px; }.home-secondary-card .text-action { margin-top: 10px; }.learning-summary { min-height: 0; padding: 20px; }.summary-metrics { grid-template-columns: 1fr; gap: 12px; }.summary-metric { padding: 0; border-left: 0; }.summary-metric span { display: inline; margin: 0 8px 0 0; }.summary-metric strong { font-size: 22px; line-height: 28px; } }
@media (prefers-reduced-motion: reduce) { .home-skeleton { animation: none; } }
</style>
