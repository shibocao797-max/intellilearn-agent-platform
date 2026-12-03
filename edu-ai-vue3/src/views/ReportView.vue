<template>
  <section class="page report-page">
    <div class="page-title-row">
      <div>
        <span class="report-eyebrow">{{ $t('Learning review') }}</span>
        <h2>{{ $t('Learning report') }}</h2>
        <p>{{ $t('Based on recorded interactions, logged study time, and reviewed quiz answers.') }}</p>
      </div>
      <div class="report-actions">
        <label class="report-range">
          <span>{{ $t('Date range') }}</span>
          <select v-model.number="rangeDays" class="control" :disabled="loading" @change="loadReport">
            <option v-for="option in rangeOptions" :key="option.value" :value="option.value">{{ option.label }}</option>
          </select>
        </label>
        <button class="ghost-button" type="button" :disabled="loading" @click="loadReport">
          <span class="material-symbols-outlined" :class="{ spin: loading }">refresh</span>
          {{ $t('Refresh') }}
        </button>
        <button class="primary-button export-button" type="button" :disabled="loading || reportError || !detailLoaded" @click="downloadReport">
          <span class="material-symbols-outlined filled">download</span>
          {{ $t('Export HTML') }}
        </button>
      </div>
    </div>

    <section v-if="!loading && !reportError" class="report-insight" aria-labelledby="report-insight-title">
      <div class="report-insight-copy">
        <span class="report-eyebrow">{{ $t('This period at a glance') }}</span>
        <div class="report-insight-heading">
          <h3 id="report-insight-title">{{ reportInsight.title }}</h3>
          <span v-if="profileSummary.status" class="status-pill" :class="profileStatusTone(profileSummary.status)">
            {{ $t('Profile:') }} {{ profileStatusLabel(profileSummary.status) }}
          </span>
        </div>
        <p>{{ reportInsight.description }}</p>
      </div>
      <div class="report-insight-actions">
        <button class="primary-button" type="button" @click="runInsightAction">
          <span class="material-symbols-outlined" aria-hidden="true">{{ reportInsight.route ?'arrow_forward' : 'refresh' }}</span>
          {{ reportInsight.actionLabel }}
        </button>
        <button v-if="profileDetailAvailable" class="ghost-button" type="button" @click="router.push('/profile')">
          <span class="material-symbols-outlined" aria-hidden="true">person_search</span>
          {{ $t('View learner profile') }}
        </button>
      </div>
    </section>

    <div v-if="loading" class="report-grid">
      <SkeletonBlock v-for="n in 6" :key="n" height="180px" />
    </div>

    <UiState
      v-else-if="reportError"
      icon="error_outline"
      :title="$t('Learning report unavailable')"
      :description="reportError"
      :action-label="$t('Reload')"
      action-icon="refresh"
      @action="loadReport"
    />

    <template v-else>
      <div class="stat-row">
        <article v-for="item in statCards" :key="item.label" class="stat-card">
          <div>
            <span>{{ item.label }}</span>
            <span class="material-symbols-outlined" :style="{ color: item.color }">{{ item.icon }}</span>
          </div>
          <strong>{{ item.value }}<small v-if="item.unit">{{ item.unit }}</small></strong>
          <p>{{ item.note }}</p>
        </article>
      </div>

      <p class="report-data-note">
        <span class="material-symbols-outlined" aria-hidden="true">info</span>
        {{ $t('Learner profile:') }} {{ profileStatusText }}{{ $t('. Study time includes only durations recorded in activity logs.') }}
      </p>
      <p v-if="reportSourceWarnings.length" class="report-source-warning" role="status">
        <span class="material-symbols-outlined" aria-hidden="true">warning</span>
        {{ $t('Some report data is temporarily unavailable:') }} {{ reportSourceWarnings.join(', ') }}{{ $t('. Missing values are shown as unavailable, rather than zero or an empty history.') }}
      </p>
      <div class="report-layout">
        <div class="left-column">
          <section class="panel heatmap-panel">
            <header>
              <div>
                <h3>{{ $t('Daily learning activity') }}</h3>
                <p>{{ $t('Activity count for') }} {{ rangeLabel }}{{ $t(', not a mastery score') }}</p>
              </div>
              <span class="panel-total">{{ behaviorAvailable ?$t('{0} active days · {1} actions', [activeDayCount, summary.rangeActions || 0]) : '—' }}</span>
            </header>

            <div v-if="!behaviorAvailable" class="report-source-unavailable">
              <span class="material-symbols-outlined" aria-hidden="true">cloud_off</span>
              <p>{{ $t('Learning activity is temporarily unavailable. Refresh and try again.') }}</p>
            </div>
            <div v-else-if="hasActivity" class="heatmap-scroll">
              <div class="heatmap-grid" :style="{ '--heatmap-columns': 7 }" role="grid" :aria-label="heatmapDescription">
                <span v-for="day in weekdays" :key="day" class="weekday">{{ day }}</span>
                <span v-for="(item, index) in paddedHeatmap" :key="`${item.date || 'blank'}-${index}`" class="heat-cell" :class="{ blank: !item.date }" :style="item.date ? { opacity: item.opacity } : undefined" :title="item.title" :aria-label="item.ariaLabel" :role="item.date ?'gridcell' : undefined"></span>
              </div>
              <div class="heatmap-meta">
                <span>{{ activeDayCount }} {{ $t('active days') }}</span>
                <span>{{ $t('Daily peak:') }} {{ $t('{0} actions', [maxActionCount]) }}</span>
              </div>
            </div>
            <div v-else class="report-empty-block">
              <span class="material-symbols-outlined" aria-hidden="true">calendar_month</span>
              <p>{{ $t('No learning activity in the') }} {{ rangeLabel.toLowerCase() }}{{ $t('. Start a chat, view a resource, or complete a quiz to record activity.') }}</p>
            </div>

            <div v-if="hasActivity" class="heat-legend" :aria-label="$t('Activity legend')">
              <span>0 </span><i></i><i class="mid"></i><i class="high"></i><span>{{ maxActionCount }} </span>
            </div>
          </section>

          <section class="panel trend-panel">
            <header>
              <div>
                <h3>{{ $t('Objective question accuracy') }}</h3>
                <p>{{ $t('Based on reviewed single-choice, multiple-choice, and fill-in-the-blank answers.') }}</p>
              </div>
              <span v-if="trendPoints.length" class="panel-total">{{ trendSummary }}</span>
            </header>

            <div v-if="!quizAvailable" class="report-source-unavailable compact">
              <span class="material-symbols-outlined" aria-hidden="true">cloud_off</span>
              <p>{{ $t('Quiz data is temporarily unavailable. Refresh and try again.') }}</p>
            </div>
            <div v-else-if="trendPoints.length > 1" class="trend-chart-wrap">
              <div class="trend-chart-content">
                <div class="trend-y-axis" aria-hidden="true">
                  <span v-for="value in trendAxisLabels" :key="value">{{ value }}%</span>
                </div>
                <div class="trend-plot">
                  <div class="trend-grid-lines" aria-hidden="true">
                    <span v-for="value in trendAxisLabels" :key="value" :style="{ top: `${100 - value}%` }"></span>
                  </div>
                  <svg class="trend-chart" viewBox="0 0 100 100" preserveAspectRatio="none" role="img" :aria-label="$t('Objective question accuracy in the {0}', [rangeLabel.toLowerCase()])">
                    <path :d="trendAreaPath" fill="var(--secondary)" opacity="0.12" />
                    <path :d="trendLinePath" fill="none" stroke="var(--secondary)" stroke-width="2" vector-effect="non-scaling-stroke" />
                  </svg>
                  <span v-for="point in trendPoints" :key="point.date" class="trend-point" :style="trendPointStyle(point)" :title="trendPointTitle(point)" :aria-label="trendPointTitle(point)"></span>
                </div>
              </div>
              <div class="trend-labels">
                <span>{{ trendPoints[0].date }}</span>
                <span>{{ trendPoints[trendPoints.length - 1].date }}</span>
              </div>
              <p class="trend-note">{{ $t('Each point shows that day\'s reviewed answers and accuracy. A trend requires data from more than one day.') }}</p>
            </div>
            <div v-else-if="trendPoints.length" class="report-empty-block compact">
              <span class="single-trend-rate">{{ formatMetric(trendPoints[0].rate) }}%</span>
              <p>{{ $t('Only one day of reviewed answers is available. A trend will appear as more days are recorded.') }}</p>
            </div>
            <div v-else class="report-empty-block compact">
              <span class="material-symbols-outlined" aria-hidden="true">query_stats</span>
              <p>{{ $t('No reviewed objective answers yet.') }}</p>
            </div>
          </section>
        </div>

        <aside class="right-column">
          <section class="panel distribution-panel">
            <header>
              <div>
                <h3>{{ $t('Activity breakdown') }}</h3>
                <p>{{ $t('Action counts for the') }} {{ rangeLabel.toLowerCase() }}{{ $t('; these do not measure mastery.') }}</p>
              </div>
            </header>
            <div v-if="!behaviorAvailable" class="report-source-unavailable compact">
              <span class="material-symbols-outlined" aria-hidden="true">cloud_off</span>
              <p>{{ $t('Learning activity is temporarily unavailable. Refresh and try again.') }}</p>
            </div>
            <template v-else-if="actionDistribution.length">
              <div class="distribution-list">
                <div v-for="item in actionDistribution" :key="item.name" class="distribution-item">
                  <div class="distribution-item-head">
                    <span><i :style="{ background: item.color }"></i>{{ item.name }}</span>
                    <strong>{{ item.percent }}% · {{ $t('{0} actions', [item.count]) }}</strong>
                  </div>
                  <div class="distribution-track" role="img" :aria-label="$t('{0}: {1}%, {2} actions', [item.name, item.percent, item.count])">
                    <span :style="{ width: `${item.percent}%`, background: item.color }"></span>
                  </div>
                </div>
              </div>
            </template>
            <div v-else class="report-empty-block compact">
              <span class="material-symbols-outlined" aria-hidden="true">donut_small</span>
              <p>{{ $t('No learning activity recorded yet.') }}</p>
            </div>
          </section>

          <section class="panel activity-panel">
            <header>
              <div>
                <h3>{{ $t('Recent activities') }}</h3>
                <p>{{ $t('Recent learning actions and submitted answers') }}</p>
              </div>
              <button v-if="recentActivities.length > activityDisplayLimit" type="button" @click="showAllActivities = !showAllActivities">
                {{ showAllActivities ?$t('Show less') : $t("View all") }}
              </button>
            </header>
            <div v-if="visibleActivities.length" class="activity-list">
              <article v-for="item in visibleActivities" :key="item.key">
                <div class="activity-icon">
                  <span class="material-symbols-outlined">{{ actionIcon(item.actionType) }}</span>
                </div>
                <div>
                  <p>{{ actionText(item) }}</p>
                  <small>{{ formatDate(item.time) }}</small>
                </div>
              </article>
            </div>
            <div v-else-if="!recentActivityAvailable" class="report-source-unavailable compact">
              <span class="material-symbols-outlined" aria-hidden="true">cloud_off</span>
              <p>{{ $t('Some recent activity is temporarily unavailable. Refresh and try again.') }}</p>
            </div>
            <div v-else class="report-empty-block compact">
              <span class="material-symbols-outlined" aria-hidden="true">history</span>
              <p>{{ $t('No recent activity.') }}</p>
            </div>
          </section>
        </aside>
      </div>
    </template>
  </section>
</template>

<script setup>
import { t } from '@/locales'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { eduApi } from '@/services/api'
import { dataOf, formatDate, percent } from '@/utils/format'
import SkeletonBlock from '@/components/SkeletonBlock.vue'
import UiState from '@/components/UiState.vue'

const rangeOptions = [
  { value: 7, label: t("Last 7 days") },
  { value: 30, label: t("Last 30 days") },
  { value: 90, label: t("Last 90 days") }
]
const weekdays = [t("Mon"), t("Tue"), t("Wed"), t("Thu"), t("Fri"), t("Sat"), t("Sun")]
const activityDisplayLimit = 8
const trendAxisLabels = [100, 75, 50, 25, 0]

const loading = ref(true)
const reportError = ref('')
const rangeDays = ref(30)
const summary = ref({})
const detailed = ref({})
const profileDetail = ref({})
const showAllActivities = ref(false)
const detailLoaded = ref(false)
const detailedLoadError = ref('')
const profileDetailAvailable = ref(false)
const profileLoadError = ref('')
const router = useRouter()

const rangeLabel = computed(() => rangeOptions.find(item => item.value === rangeDays.value)?.label || t("Last {0} days", [rangeDays.value]))
const behaviorAvailable = computed(() => summary.value.behaviorAvailable === true)
const quizAvailable = computed(() => summary.value.quizAvailable === true)
const sourceErrors = computed(() => [...new Set([
  ...(Array.isArray(summary.value.sourceErrors) ? summary.value.sourceErrors : []),
  ...(Array.isArray(detailed.value.sourceErrors) ? detailed.value.sourceErrors : [])
])])
const reportSourceWarnings = computed(() => [...new Set([
  ...sourceErrors.value,
  ...(detailedLoadError.value ? [t("Recent activities")] : []),
  ...(profileLoadError.value ? [t("Learner profile")] : [])
])])
const recentActivityAvailable = computed(() => detailLoaded.value && detailed.value.behaviorActivityAvailable !== false && detailed.value.quizActivityAvailable !== false)
const profileOverview = computed(() => {
  const payload = profileDetail.value
  const view = payload && typeof payload.profileView === 'object' && !Array.isArray(payload.profileView) ? payload.profileView : {}
  const overview = payload && typeof payload.overview === 'object' && !Array.isArray(payload.overview)
    ? payload.overview
    : view.overview && typeof view.overview === 'object' ? view.overview : {}
  return overview
})
const profileSummary = computed(() => {
  const overview = profileOverview.value
  const dimensionCount = Number(overview.dimensionCount ?? profileDetail.value.dimensionCount ?? 0)
  const evidenceCount = Number(overview.evidenceCount ?? 0)
  return {
    status: String(overview.status || profileDetail.value.profileView?.overallStatus || '').toUpperCase(),
    dimensionCount: Number.isFinite(dimensionCount) ? dimensionCount : 0,
    evidenceCount: Number.isFinite(evidenceCount) ? evidenceCount : 0,
    pending: Number(overview.pendingConfirmationCount || 0),
    confirmed: Number(overview.confirmedCount || 0),
    verified: Number(overview.verifiedDimensionCount || 0),
    recorded: Number(overview.recordedDimensionCount || 0)
  }
})
const profileStatusText = computed(() => {
  const item = profileSummary.value
  if (!profileDetailAvailable.value) return t("Profile status is temporarily unavailable.")
  if (!item.dimensionCount && !item.evidenceCount) return t("No profile evidence recorded yet")
  const parts = [t("{0} dimensions", [item.dimensionCount])]
  if (item.verified) parts.push(t('Verified: {0}', [item.verified]))
  if (item.confirmed) parts.push(t('Confirmed: {0}', [item.confirmed]))
  if (item.pending) parts.push(t('Awaiting confirmation: {0}', [item.pending]))
  return parts.join(', ')
})
const reportInsight = computed(() => {
  const actions = Number(summary.value.rangeActions || 0)
  const assessed = Number(summary.value.quizAssessedTotal || 0)
  const pendingProfile = profileSummary.value.pending
  const rate = Number(summary.value.quizCorrectRate)

  if (!behaviorAvailable.value && !quizAvailable.value) {
    return {
      title: t("Report data is temporarily unavailable"),
      description: t("Learning activity and quiz data could not be loaded. Refresh to view this period."),
      actionLabel: t("Reload"),
      route: ''
    }
  }
  if (!behaviorAvailable.value) {
    return {
      title: t("Learning activity is temporarily unavailable"),
      description: t("Quiz data is available, but activity counts and study time could not be loaded. Missing values remain unavailable until you refresh successfully."),
      actionLabel: t("Reload"),
      route: ''
    }
  }
  if (!quizAvailable.value) {
    return {
      title: t("Quiz data is temporarily unavailable"),
      description: t("Learning activity is available, but reviewed answers could not be loaded. Missing data does not mean that no quizzes were completed."),
      actionLabel: t("Reload"),
      route: ''
    }
  }
  if (actions === 0 && assessed === 0) {
    return {
      title: t("No learning records for this period yet"),
      description: t("Start an AI chat, study a resource, or complete a quiz to build your learning history."),
      actionLabel: t("Start learning"),
      route: '/chat'
    }
  }
  if (assessed === 0) {
    return {
      title: t("Learning activity recorded; try a quiz next"),
      description: t("The {0} include {1} learning actions, but no reviewed objective answers yet. Quiz performance is not available.", [rangeLabel.value.toLowerCase(), actions]),
      actionLabel: t("Take a quiz"),
      route: '/quiz'
    }
  }
  if (assessed < 5) {
    return {
      title: t("More quiz answers are needed for a reliable trend"),
      description: t("Only {0} objective answers were reviewed in the {1}. Treat the current accuracy as an early record and continue practicing.", [assessed, rangeLabel.value.toLowerCase()]),
      actionLabel: t("Continue practicing"),
      route: '/quiz'
    }
  }
  if (Number.isFinite(rate) && rate < 60) {
    return {
      title: t("Objective question accuracy needs attention"),
      description: t("{0} objective answers were reviewed in the {1}, with {2}% accuracy. Review incorrect answers to identify topics for further practice.", [assessed, rangeLabel.value.toLowerCase(), formatMetric(rate)]),
      actionLabel: t("Practice now"),
      route: '/quiz'
    }
  }
  if (pendingProfile > 0) {
    return {
      title: t("Your profile has insights awaiting confirmation"),
      description: t("{0} objective answers were reviewed in the {1}. Your profile has {2} insights awaiting your confirmation.", [assessed, rangeLabel.value.toLowerCase(), pendingProfile]),
      actionLabel: t("View profile"),
      route: '/profile'
    }
  }
  return {
    title: t("Keep building your learning history"),
    description: t("{0} objective answers were reviewed in the {1}, with {2}% accuracy. More learning records will make future trends more informative.", [assessed, rangeLabel.value.toLowerCase(), formatMetric(rate)]),
    actionLabel: t("Continue learning"),
    route: '/chat'
  }
})
const statCards = computed(() => {
  const assessed = Number(summary.value.quizAssessedTotal || 0)
  const pending = Number(summary.value.quizPendingReview || 0)
  const correctRate = summary.value.quizCorrectRate
  const todayActions = Number(summary.value.todayActions || 0)
  const todayMinutes = Number(summary.value.todayMinutes || 0)
  return [
    {
      label: t("Learning actions today"),
      value: behaviorAvailable.value ? todayActions : '—',
      unit: behaviorAvailable.value ?'' : '',
      note: behaviorAvailable.value
        ? (todayActions === 0 ?t("No learning actions today") : todayMinutes > 0 ?t("{0} minutes logged", [todayMinutes]) : t("Activity recorded without a logged duration"))
        : t("Learning activity is temporarily unavailable"),
      icon: 'touch_app',
      color: 'var(--secondary)'
    },
    {
      label: t("Logged study time · {0}", [rangeLabel.value.toLowerCase()]),
      value: behaviorAvailable.value ? formatMetric(summary.value.rangeStudyHours) : '—',
      unit: behaviorAvailable.value ?t(" hours") : '',
      note: behaviorAvailable.value ?t("{0} actions; includes only logged durations", [Number(summary.value.rangeActions || 0)]) : t("Learning activity is temporarily unavailable"),
      icon: 'timer',
      color: 'var(--primary)'
    },
    {
      label: t("Objective question accuracy"),
      value: quizAvailable.value ? (assessed ? percent(correctRate) : t("None yet")) : '—',
      unit: quizAvailable.value && assessed ?'%' : '',
      note: quizAvailable.value ? (assessed ?t("{0} reviewed answers{1}", [assessed, pending ? ` · ${t('{0} answers awaiting review', [pending])}` : '']) : (pending ?t("{0} answers awaiting review", [pending]) : t("Available after objective answers are reviewed"))) : t("Quiz data is temporarily unavailable"),
      icon: 'quiz',
      color: 'var(--primary)'
    },
    {
      label: t("Current learning streak"),
      value: behaviorAvailable.value ? Number(summary.value.consecutiveDays || 0) : '—',
      unit: behaviorAvailable.value ? t('days') : '',
      note: behaviorAvailable.value ?t("Consecutive days with recorded activity, including today") : t("Learning activity is temporarily unavailable"),
      icon: 'local_fire_department',
      color: 'var(--success)'
    }
  ]
})

const dailyActivity = computed(() => Array.isArray(summary.value.dailyActivity) ? summary.value.dailyActivity : [])
const hasActivity = computed(() => dailyActivity.value.some(item => Number(item.actionCount || 0) > 0))
const activeDayCount = computed(() => dailyActivity.value.filter(item => Number(item.actionCount || 0) > 0).length)
const maxActionCount = computed(() => Math.max(0, ...dailyActivity.value.map(item => Number(item.actionCount || 0))))
const paddedHeatmap = computed(() => {
  if (!dailyActivity.value.length) return []
  const firstDate = new Date(`${dailyActivity.value[0].date}T00:00:00`)
  const blankCount = Number.isNaN(firstDate.getTime()) ? 0 : (firstDate.getDay() + 6) % 7
  const peak = Math.max(1, ...dailyActivity.value.map(item => Number(item.actionCount || 0)))
  const blanks = Array.from({ length: blankCount }, () => ({ date: '', opacity: 0, title: '' }))
  const items = dailyActivity.value.map(item => {
    const count = Number(item.actionCount || 0)
    const minutes = Number(item.minutes || 0)
    return {
      date: item.date,
      opacity: count ? Math.min(1, 0.24 + (count / peak) * 0.76) : 0.08,
      title: t("{0}: {1} learning actions, {2} minutes logged", [item.date, count, formatMetric(minutes)]),
      ariaLabel: t("{0}, {1} learning actions, {2} minutes logged", [item.date, count, formatMetric(minutes)])
    }
  })
  return [...blanks, ...items]
})

const heatmapDescription = computed(() => {
  const activeDays = dailyActivity.value.filter(item => Number(item.actionCount || 0) > 0)
  if (!activeDays.length) return t("No learning activity in the {0}.", [rangeLabel.value.toLowerCase()])
  const busiestDay = activeDays.reduce((current, item) => Number(item.actionCount || 0) > Number(current.actionCount || 0) ? item : current)
  return t("{0} learning actions across {1} active days in the {2}. The busiest day was {3}, with {4} actions.", [Number(summary.value.rangeActions || 0), activeDays.length, rangeLabel.value.toLowerCase(), busiestDay.date, Number(busiestDay.actionCount || 0)])
})

const actionDistribution = computed(() => {
  const raw = Array.isArray(summary.value.actionDistribution) ? summary.value.actionDistribution : []
  const total = raw.reduce((sum, item) => sum + Number(item.count || 0), 0)
  if (!total) return []
  const colors = ['var(--primary)', 'var(--secondary)', 'var(--success)', 'var(--tertiary-fixed-dim)', 'var(--warning)']
  return raw.map((item, index) => ({
    name: actionName(item.actionType),
    count: Number(item.count || 0),
    percent: Math.round(Number(item.count || 0) / total * 100),
    color: colors[index % colors.length]
  }))
})

const trendPoints = computed(() => {
  const raw = Array.isArray(summary.value.quizTrend) ? summary.value.quizTrend : []
  return raw
    .map(item => {
      const assessed = Number(item.assessed_count ?? item.assessedCount ?? 0)
      const correct = Number(item.correct_count ?? item.correctCount ?? 0)
      if (!Number.isFinite(assessed) || !Number.isFinite(correct) || assessed <= 0) return null
      return {
        date: String(item.date || '').slice(0, 10),
        rate: correct / assessed * 100,
        assessed,
        correct
      }
    })
    .filter(item => item && item.date && Number.isFinite(item.rate))
})

const trendSummary = computed(() => {
  const total = trendPoints.value.reduce((sum, item) => sum + item.assessed, 0)
  return t("{0} days · {1} answers", [trendPoints.value.length, total])
})

const trendLinePath = computed(() => createTrendPath(trendPoints.value))
const trendAreaPath = computed(() => {
  const line = trendLinePath.value
  return line ?`${line} L 100 100 L 0 100 Z` : ''
})

const recentActivities = computed(() => {
  const logs = Array.isArray(detailed.value.recentLogs) ? detailed.value.recentLogs : []
  const quizRecords = Array.isArray(detailed.value.quizRecords) ? detailed.value.quizRecords : []
  const activityLogs = detailed.value.quizActivityAvailable === false
    ? logs
    : logs.filter(item => String(item.actionType || item.type || '').toUpperCase() !== 'ANSWER_QUIZ')
  return [
    ...activityLogs.map(item => ({ ...item, key: `log-${item.id}`, time: item.createTime, source: 'log' })),
    ...quizRecords.map(item => ({ ...item, key: `quiz-${item.id}`, time: item.answerTime || item.createTime, actionType: 'ANSWER_QUIZ', source: 'quiz' }))
  ]
    .filter(item => item.time)
    .sort((left, right) => new Date(right.time).getTime() - new Date(left.time).getTime())
})

const visibleActivities = computed(() => showAllActivities.value ? recentActivities.value : recentActivities.value.slice(0, activityDisplayLimit))

function actionName(type) {
  const map = {
    VIEW_RESOURCE: t("View resources"),
    CONVERSATION: t("AI Chat"),
    GENERATE_RESOURCE: t("Generate resources"),
    ANSWER_QUIZ: t("Question bank practice"),
    START_QUIZ: t("Start practice"),
    COMPLETE_NODE: t("Complete learning node"),
    DELETE_RESOURCE: t("Resource management")
  }
  return map[type] || type || t("Learning activity")
}

function actionIcon(type) {
  const map = {
    VIEW_RESOURCE: 'description',
    CONVERSATION: 'smart_toy',
    GENERATE_RESOURCE: 'auto_awesome',
    ANSWER_QUIZ: 'quiz',
    START_QUIZ: 'play_circle',
    COMPLETE_NODE: 'task_alt',
    DELETE_RESOURCE: 'folder_delete'
  }
  return map[type] || 'history'
}

function actionText(item) {
  if (item.source === 'quiz') {
    const score = item.score === undefined || item.score === null ?t("Submitted") : t("Score {0}", [item.score])
    const result = item.isCorrect === true ?t("Correct answer") : item.isCorrect === false ?t("Wrong answer") : ''
    const question = item.questionId ?t("Question #{0}", [item.questionId]) : t("Objective questions")
    return t("Completed {0}{1} · {2}", [question, result ?` · ${result}` : '', score])
  }
  const subject = activitySubject(item)
  return subject ?`${actionName(item.actionType || item.type)} · ${subject}` : actionName(item.actionType || item.type)
}

function activitySubject(item) {
  const metadata = parseMetadata(item.metadataJson)
  const subject = metadata.title || metadata.resourceTitle || metadata.topic || metadata.name || metadata.subject
  if (subject) return String(subject)
  if (item.targetId) return `${String(item.targetType || '').toLowerCase() === 'resource' ?t("Resource") : t("Item")} #${item.targetId}`
  return ''
}

function parseMetadata(value) {
  if (!value) return {}
  if (typeof value === 'object' && !Array.isArray(value)) return value
  try {
    const parsed = JSON.parse(value)
    return parsed && typeof parsed === 'object' && !Array.isArray(parsed) ? parsed : {}
  } catch {
    return {}
  }
}

function trendPointStyle(point) {
  const index = trendPoints.value.findIndex(item => item.date === point.date)
  const left = trendPointX(trendPoints.value, point, index)
  const top = 100 - Math.max(0, Math.min(100, point.rate))
  return { left: `${left}%`, top: `${top}%` }
}

function trendPointTitle(point) {
  return t("{0}: {1}% accuracy, {2} reviewed answers, {3} correct", [point.date, formatMetric(point.rate), point.assessed, point.correct])
}

function trendPointX(points, point, index) {
  if (points.length <= 1) return 50
  const start = Date.parse(`${points[0].date}T00:00:00`)
  const end = Date.parse(`${points[points.length - 1].date}T00:00:00`)
  const current = Date.parse(`${point.date}T00:00:00`)
  if (!Number.isFinite(start) || !Number.isFinite(end) || !Number.isFinite(current) || end <= start) {
    return index / (points.length - 1) * 100
  }
  return Math.max(0, Math.min(100, (current - start) / (end - start) * 100))
}

function profileStatusLabel(status) {
  return {
    INSUFFICIENT_EVIDENCE: t("Insufficient samples"),
    PENDING_CONFIRMATION: t("To be confirmed"),
    PARTIALLY_CONFIRMED: t("Partial confirmation"),
    CONFIRMED: t("Confirmed"),
    REJECTED: t("Rejected"),
    VERIFIED: t("Verified"),
    RECORDED: t("Recorded")
  }[status] || t("Status unknown")
}

function profileStatusTone(status) {
  if (status === 'PENDING_CONFIRMATION' || status === 'INSUFFICIENT_EVIDENCE') return 'warning'
  if (status === 'CONFIRMED' || status === 'VERIFIED') return 'success'
  return ''
}

function runInsightAction() {
  if (reportInsight.value.route) {
    router.push(reportInsight.value.route)
    return
  }
  loadReport()
}

function createTrendPath(points) {
  if (!points.length) return ''
  return points.map((item, index) => {
    const x = trendPointX(points, item, index)
    const y = 100 - Math.max(0, Math.min(100, item.rate))
    return `${index ?'L' : 'M'} ${x.toFixed(2)} ${y.toFixed(2)}`
  }).join(' ')
}

function formatMetric(value) {
  const number = Number(value || 0)
  if (!Number.isFinite(number)) return 0
  return Math.round(number * 10) / 10
}

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>'"]/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', "'": '&#39;', '"': '&quot;' })[char])
}

function downloadReport() {
  const summaryRows = statCards.value.map(item => `<tr><th>${escapeHtml(item.label)}</th><td>${escapeHtml(item.value)} ${escapeHtml(item.unit)}</td><td>${escapeHtml(item.note)}</td></tr>`).join('')
  const distributionRows = actionDistribution.value.map(item => `<li>${escapeHtml(t('{0}: {1}%, {2} actions', [item.name, item.percent, item.count]))}</li>`).join('') || `<li>${escapeHtml(t('No learning activity recorded yet.'))}</li>`
  const trendRows = trendPoints.value.map(item => `<li>${escapeHtml(t('{0}: {1}% accuracy, {2} reviewed answers, {3} correct', [item.date, formatMetric(item.rate), item.assessed, item.correct]))}</li>`).join('') || `<li>${escapeHtml(t('No reviewed objective answer trends yet.'))}</li>`
  const activityRows = recentActivities.value.slice(0, 20).map(item => `<li>${escapeHtml(formatDate(item.time))} · ${escapeHtml(actionText(item))}</li>`).join('') || `<li>${escapeHtml(t('No recent activity.'))}</li>`
  const label = key => escapeHtml(t(key))
  const sourceWarning = reportSourceWarnings.value.length
    ? `<p class="warning">${escapeHtml(t('Some data sources are unavailable: {0}', [reportSourceWarnings.value.join(', ')]))}</p>`
    : ''
  const documentHtml = `<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><title>${label('Learning report')}</title><style>body{font:14px/1.6 -apple-system,BlinkMacSystemFont,"Microsoft YaHei",sans-serif;color:#0d1c2e;max-width:860px;margin:48px auto;padding:0 24px}h1{font-size:28px}h2{margin-top:32px;font-size:20px}table{width:100%;border-collapse:collapse}th,td{padding:12px;border:1px solid #dce3f2;text-align:left}th{width:30%;background:#f4f7ff}li{margin:6px 0}.meta{color:#5d6472}.insight{padding:16px;border-left:4px solid #1f4b7a;background:#f4f7ff}.warning{color:#9a6700}@media print{body{margin:0}}</style></head><body><h1>${label('Learning report')}</h1><p class="meta">${label('Date range')}: ${escapeHtml(rangeLabel.value)} · ${label('Exported')}: ${escapeHtml(formatDate(new Date()))}</p><div class="insight"><strong>${escapeHtml(reportInsight.value.title)}</strong><p>${escapeHtml(reportInsight.value.description)}</p></div><h2>${label('Learning overview')}</h2><table>${summaryRows}</table><h2>${label('Learner profile')}</h2><p>${escapeHtml(profileStatusText.value)}</p><h2>${label('Activity breakdown')}</h2><ul>${distributionRows}</ul><h2>${label('Accuracy trend')}</h2><ul>${trendRows}</ul><h2>${label('Recent activities')}</h2><ul>${activityRows}</ul>${sourceWarning}</body></html>`
  const blob = new Blob([documentHtml], { type: 'text/html;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = `eduai-learning-report-${rangeDays.value}d.html`
  anchor.click()
  URL.revokeObjectURL(url)
}

async function loadReport() {
  loading.value = true
  reportError.value = ''
  showAllActivities.value = false
  detailLoaded.value = false
  detailedLoadError.value = ''
  profileDetailAvailable.value = false
  profileLoadError.value = ''
  try {
    const params = { rangeDays: rangeDays.value }
    const [summaryResult, detailResult, profileResult] = await Promise.allSettled([
      eduApi.reportSummary(params),
      eduApi.reportDetailed(params),
      eduApi.profileDetail()
    ])
    const summaryPayload = summaryResult.status === 'fulfilled' ? reportPayloadOf(summaryResult.value) : null
    const detailPayload = detailResult.status === 'fulfilled' ? detailedPayloadOf(detailResult.value) : null
    const profilePayload = profileResult.status === 'fulfilled' ? profileDetailPayloadOf(profileResult.value) : null
    const availableSummary = summaryPayload || detailPayload

    if (!availableSummary) {
      throw new Error(firstLoadError(summaryResult, detailResult))
    }

    summary.value = availableSummary
    detailed.value = detailPayload || {}
    profileDetail.value = profilePayload || {}
    detailLoaded.value = Boolean(detailPayload)
    profileDetailAvailable.value = Boolean(profilePayload)
    if (!detailPayload) {
      detailedLoadError.value = detailResult.status === 'rejected'
        ? detailResult.reason?.message || t("Recent activity is temporarily unavailable.")
        : t("Recent activity data is incomplete. Refresh and try again.")
    }
    if (!profilePayload) {
      profileLoadError.value = profileResult.status === 'rejected'
        ? profileResult.reason?.message || t("Learner profile data is temporarily unavailable.")
        : t("Profile data is incomplete. Refresh and try again.")
    }
    const serverRangeDays = Number(summary.value.rangeDays)
    if (rangeOptions.some(item => item.value === serverRangeDays)) {
      rangeDays.value = serverRangeDays
    }
  } catch (error) {
    console.warn(t("Learning report failed to load"), error)
    summary.value = {}
    detailed.value = {}
    profileDetail.value = {}
    reportError.value = error?.message || t("Please check the network and reload.")
  } finally {
    loading.value = false
  }
}

function reportPayloadOf(response) {
  const payload = dataOf(response, null)
  if (!payload || typeof payload !== 'object' || Array.isArray(payload)) return null
  const requiredKeys = [
    'rangeDays', 'behaviorAvailable', 'quizAvailable', 'todayActions', 'todayMinutes',
    'rangeStudyHours', 'rangeActions', 'consecutiveDays', 'dailyActivity',
    'actionDistribution', 'quizTrend'
  ]
  if (!requiredKeys.every(key => Object.prototype.hasOwnProperty.call(payload, key))) return null
  if (!Number.isFinite(Number(payload.rangeDays))) return null
  if (typeof payload.behaviorAvailable !== 'boolean' || typeof payload.quizAvailable !== 'boolean') return null
  if (!Array.isArray(payload.dailyActivity) || !Array.isArray(payload.actionDistribution) || !Array.isArray(payload.quizTrend)) return null
  return payload
}

function detailedPayloadOf(response) {
  const payload = reportPayloadOf(response)
  if (!payload) return null
  const requiredKeys = ['behaviorActivityAvailable', 'quizActivityAvailable', 'recentLogs', 'quizRecords']
  if (!requiredKeys.every(key => Object.prototype.hasOwnProperty.call(payload, key))) return null
  if (typeof payload.behaviorActivityAvailable !== 'boolean' || typeof payload.quizActivityAvailable !== 'boolean') return null
  if (!Array.isArray(payload.recentLogs) || !Array.isArray(payload.quizRecords)) return null
  return payload
}

function profileDetailPayloadOf(response) {
  const payload = dataOf(response, null)
  if (!payload || typeof payload !== 'object' || Array.isArray(payload)) return null
  if (!payload.profileView || typeof payload.profileView !== 'object' || Array.isArray(payload.profileView)) return null
  const overview = payload.overview || payload.profileView.overview
  if (!overview || typeof overview !== 'object' || Array.isArray(overview)) return null
  return payload
}

function firstLoadError(summaryResult, detailResult) {
  const rejected = [summaryResult, detailResult].find(result => result.status === 'rejected')
  if (rejected?.reason?.message) return rejected.reason.message
  return t("Report data is incomplete. Please reload and try again.")
}

onMounted(loadReport)
</script>

<style scoped>
.report-eyebrow {
  display: block;
  margin-bottom: 4px;
  color: var(--primary);
  font-size: 13px;
  font-weight: 700;
  line-height: 18px;
}

.report-actions,
.report-range,
.heatmap-panel header,
.trend-panel header,
.distribution-panel header,
.activity-panel header,
.profile-actions {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
}

.report-actions {
  flex: 0 0 auto;
  flex-wrap: nowrap;
  justify-content: flex-end;
}

.report-actions button,
.report-range {
  white-space: nowrap;
}

.report-insight {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-xl);
  margin-bottom: var(--space-lg);
  padding: var(--space-lg) var(--space-xl);
  border: 1px solid color-mix(in srgb, var(--primary) 18%, var(--outline-variant));
  border-left: 4px solid var(--primary);
  border-radius: var(--radius-lg);
  background: color-mix(in srgb, var(--primary-fixed) 34%, var(--surface-container-lowest));
}

.report-insight-copy {
  min-width: 0;
}

.report-insight-heading {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-sm);
}

.report-insight-heading h3 {
  margin: 0;
  color: var(--on-surface);
  font-size: 22px;
  line-height: 30px;
}

.report-insight-copy > p {
  max-width: 760px;
  margin: var(--space-xs) 0 0;
  color: var(--on-surface-variant);
  font-size: 14px;
  line-height: 22px;
}

.report-insight-actions {
  display: flex;
  flex: 0 0 auto;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: var(--space-sm);
}

.report-insight-actions .primary-button,
.report-insight-actions .ghost-button {
  width: auto;
}

.report-range {
  color: var(--on-surface-variant);
  font-size: 13px;
  font-weight: 600;
}

.report-range .control {
  width: 116px;
}

.export-button {
  width: auto;
}

.report-grid,
.stat-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-lg);
  margin-bottom: var(--space-lg);
}

.stat-card {
  min-height: 156px;
  display: flex;
  flex-direction: column;
  gap: var(--space-sm);
  padding: var(--space-lg);
  border: 1px solid var(--outline-variant);
  border-radius: var(--radius-lg);
  background: var(--surface-container-lowest);
  box-shadow: var(--shadow-soft);
}

.stat-card > div {
  display: flex;
  justify-content: space-between;
  color: var(--on-surface-variant);
  font-size: 14px;
  font-weight: 600;
}

.stat-card strong {
  color: var(--on-surface);
  font-size: 32px;
  line-height: 40px;
}

.stat-card small {
  margin-left: var(--space-xs);
  color: var(--on-surface-variant);
  font-size: 16px;
  font-weight: 400;
}

.stat-card p,
.report-data-note,
.heatmap-panel header p,
.trend-panel header p,
.distribution-panel header p,
.activity-panel header p {
  margin: 0;
  color: var(--on-surface-variant);
  font-size: 14px;
  line-height: 20px;
}

.stat-card p {
  margin-top: auto;
}

.report-data-note {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
  margin: calc(-1 * var(--space-sm)) 0 var(--space-lg);
}

.report-source-warning {
  display: flex;
  align-items: flex-start;
  gap: var(--space-xs);
  margin: calc(-1 * var(--space-sm)) 0 var(--space-lg);
  color: var(--warning);
  font-size: 14px;
  line-height: 20px;
}

.report-source-warning .material-symbols-outlined {
  flex: 0 0 auto;
  font-size: 18px;
}

.report-data-note .material-symbols-outlined {
  color: var(--primary);
  font-size: 18px;
}

.report-layout {
  min-width: 0;
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(300px, 1fr);
  gap: var(--space-lg);
}

.left-column,
.right-column {
  min-width: 0;
  display: grid;
  align-content: start;
  gap: var(--space-lg);
}

.report-layout .panel {
  min-width: 0;
}

.heatmap-panel header,
.trend-panel header,
.distribution-panel header,
.activity-panel header {
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--space-md);
}

.heatmap-panel h3,
.trend-panel h3,
.distribution-panel h3,
.activity-panel h3 {
  margin: 0 0 4px;
  font-size: 20px;
  line-height: 28px;
}

.panel-total {
  flex: 0 0 auto;
  padding: 4px 8px;
  border-radius: var(--radius-sm);
  background: var(--surface-container);
  color: var(--on-surface-variant);
  font-size: 12px;
  font-weight: 700;
}

.heatmap-scroll {
  min-width: 0;
  max-width: 100%;
  overflow-x: auto;
}

.heatmap-grid {
  min-width: 520px;
  display: grid;
  grid-template-columns: repeat(var(--heatmap-columns), minmax(0, 1fr));
  gap: var(--space-xs);
}

.weekday {
  color: var(--on-surface-variant);
  font-size: 11px;
  text-align: center;
}

.heat-cell {
  aspect-ratio: 1;
  border-radius: var(--radius-sm);
  background: var(--primary);
  cursor: help;
}

.heat-cell.blank {
  visibility: hidden;
}

.heat-legend {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: var(--space-xs);
  margin-top: var(--space-sm);
  color: var(--on-surface-variant);
  font-size: 11px;
}

.heat-legend i {
  width: 10px;
  height: 10px;
  border-radius: 2px;
  background: var(--primary);
  opacity: 0.25;
}

.heat-legend .mid { opacity: 0.6; }
.heat-legend .high { opacity: 1; }

.heatmap-meta {
  display: flex;
  justify-content: space-between;
  gap: var(--space-sm);
  margin-top: var(--space-sm);
  color: var(--on-surface-variant);
  font-size: 12px;
}

.trend-chart-wrap {
  min-height: 240px;
}

.trend-chart-content {
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr);
  gap: var(--space-sm);
}

.trend-y-axis {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 0 0 1px;
  color: var(--on-surface-variant);
  font-size: 11px;
  line-height: 16px;
  text-align: right;
}

.trend-plot {
  position: relative;
  height: 220px;
  min-width: 0;
}

.trend-grid-lines,
.trend-chart {
  position: absolute;
  inset: 0;
}

.trend-grid-lines {
  pointer-events: none;
}

.trend-grid-lines span {
  position: absolute;
  right: 0;
  left: 0;
  border-top: 1px solid var(--outline-variant);
}

.trend-chart {
  width: 100%;
  height: 100%;
  overflow: visible;
}

.trend-point {
  position: absolute;
  z-index: 2;
  width: 8px;
  height: 8px;
  transform: translate(-50%, -50%);
  border: 2px solid var(--surface-container-lowest);
  border-radius: 50%;
  background: var(--secondary);
  box-shadow: 0 0 0 1px var(--secondary);
  cursor: help;
}

.trend-labels {
  display: flex;
  justify-content: space-between;
  margin-top: var(--space-xs);
  color: var(--on-surface-variant);
  font-size: 12px;
}

.trend-note {
  margin: var(--space-sm) 0 0;
  color: var(--on-surface-variant);
  font-size: 12px;
  line-height: 18px;
}

.distribution-list {
  display: grid;
  gap: var(--space-md);
  margin-top: var(--space-lg);
}

.distribution-item {
  display: grid;
  gap: var(--space-xs);
}

.distribution-item-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-sm);
}

.distribution-item-head span {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
}

.distribution-item-head i {
  width: 12px;
  height: 12px;
  border-radius: 50%;
}

.distribution-item-head strong {
  color: var(--on-surface);
  font-size: 13px;
  white-space: nowrap;
}

.distribution-track {
  height: 8px;
  overflow: hidden;
  border-radius: 9999px;
  background: var(--surface-container);
}

.distribution-track span {
  display: block;
  height: 100%;
  min-width: 4px;
  border-radius: inherit;
}

.activity-panel header button {
  border: 0;
  background: transparent;
  color: var(--primary);
  font-weight: 700;
  cursor: pointer;
}

.activity-list {
  display: grid;
  gap: var(--space-sm);
  max-height: 460px;
  overflow-y: auto;
}

.activity-list article {
  display: flex;
  align-items: flex-start;
  gap: var(--space-sm);
}

.activity-icon {
  width: 32px;
  height: 32px;
  flex: 0 0 auto;
  display: grid;
  place-items: center;
  border: 1px solid color-mix(in srgb, var(--secondary) 18%, var(--outline-variant));
  border-radius: 50%;
  background: color-mix(in srgb, var(--secondary-fixed) 46%, var(--surface-container-lowest));
  color: var(--secondary);
}

.activity-icon .material-symbols-outlined {
  font-size: 16px;
}

.activity-list p {
  margin: 0;
}

.activity-list small {
  color: var(--on-surface-variant);
}

.report-empty-block {
  min-height: 148px;
  display: grid;
  place-items: center;
  align-content: center;
  gap: var(--space-sm);
  padding: var(--space-lg);
  border: 1px dashed var(--outline-variant);
  border-radius: var(--radius-md);
  color: var(--on-surface-variant);
  text-align: center;
}

.report-source-unavailable {
  min-height: 148px;
  display: grid;
  place-items: center;
  align-content: center;
  gap: var(--space-sm);
  padding: var(--space-lg);
  border: 1px dashed color-mix(in srgb, var(--warning) 46%, var(--outline-variant));
  border-radius: var(--radius-md);
  color: var(--warning);
  text-align: center;
}

.report-source-unavailable.compact {
  min-height: 118px;
}

.report-source-unavailable .material-symbols-outlined {
  font-size: 30px;
}

.report-source-unavailable p {
  max-width: 460px;
  margin: 0;
  line-height: 22px;
}

.report-empty-block.compact {
  min-height: 118px;
}

.report-empty-block .material-symbols-outlined {
  color: var(--outline);
  font-size: 30px;
}

.report-empty-block p {
  max-width: 460px;
  margin: 0;
  line-height: 22px;
}

.single-trend-rate {
  color: var(--secondary);
  font-size: 28px;
  font-weight: 700;
  line-height: 36px;
}

@media (prefers-reduced-motion: reduce) {
  .report-page .spin {
    animation: none;
  }
}

@media (max-width: 1180px) {
  .report-page .page-title-row {
    align-items: stretch;
    flex-direction: column;
  }

  .report-actions {
    justify-content: flex-start;
  }

  .report-grid,
  .stat-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .report-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .report-insight {
    align-items: stretch;
    flex-direction: column;
    gap: var(--space-lg);
    padding: var(--space-lg);
  }

  .report-insight-actions {
    justify-content: stretch;
  }

  .report-insight-actions .primary-button,
  .report-insight-actions .ghost-button {
    flex: 1 1 160px;
  }

  .report-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .report-range {
    justify-content: space-between;
  }

  .report-range .control {
    width: 150px;
  }

  .heatmap-meta {
    align-items: flex-start;
    flex-direction: column;
  }

  .report-grid,
  .stat-row {
    grid-template-columns: 1fr;
  }
}
</style>
