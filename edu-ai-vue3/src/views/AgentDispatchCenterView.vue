<template>
  <section class="page agent-page">
    <header class="agent-header">
      <div>
        <span class="agent-kicker">{{ $t('AI AGENT WORKSPACE') }}</span>
        <h1>{{ $t('Agent workspace') }}</h1>
        <p>{{ coordinatorNickname }} {{ $t('and specialist agents work together on your task.') }}</p>
      </div>

      <div class="header-status" role="status" aria-live="polite">
        <span class="status-dot" :class="coordinatorTone" aria-hidden="true"></span>
        <div>
          <strong>{{ statusTitle }}</strong>
          <small>{{ activeSessionLabel }}</small>
        </div>
      </div>
    </header>

    <form class="agent-command" :aria-label="$t('Start Agent Collaboration')" @submit.prevent="dispatchCommand">
      <span class="material-symbols-outlined command-icon" aria-hidden="true">terminal</span>
      <label class="sr-only" for="agent-command-input">{{ $t('Learning task') }}</label>
      <input
        id="agent-command-input"
        v-model.trim="command"
        type="text"
        :disabled="dispatching"
        :placeholder="$t('Enter a task, such as creating binary tree learning resources')"
      />
      <span class="command-context">{{ selectedAgentKeys.length ?$t('{0} agents selected', [selectedAgentKeys.length]) : $t('Waiting for a task') }}</span>
      <button class="command-clear" type="button" :disabled="dispatching || !command" :aria-label="$t('Clear task input')" :title="$t('Clear task input')" @click="clearCommand">
        <span class="material-symbols-outlined" aria-hidden="true">close</span>
      </button>
      <button v-if="canCancel || isCancelling" class="command-cancel" type="button" :disabled="cancellationPending || isCancelling" @click="cancelCurrentTask">
        <span class="material-symbols-outlined" aria-hidden="true">stop_circle</span>
        <span>{{ cancellationPending || isCancelling ?$t('Canceling') : $t('Cancel task') }}</span>
      </button>
      <button v-else class="command-submit" type="submit" :disabled="starting || !command">
        <span class="material-symbols-outlined" aria-hidden="true">{{ starting ?'progress_activity' : 'play_arrow' }}</span>
        <span>{{ starting ?$t('Starting') : $t("Start collaboration") }}</span>
      </button>
    </form>

    <div v-if="runtimeNotice" class="runtime-notice" :class="runtimeNotice.tone" :role="runtimeNotice.tone === 'error' ?'alert' : 'status'">
      <span class="material-symbols-outlined" aria-hidden="true">{{ runtimeNotice.icon }}</span>
      <div>
        <strong>{{ runtimeNotice.title }}</strong>
        <p>{{ runtimeNotice.message }}</p>
      </div>
      <button v-if="runtimeNotice.retryable" type="button" :title="$t('Retry connection now')" :aria-label="$t('Retry connection now')" @click="retryNow">
        <span class="material-symbols-outlined" aria-hidden="true">sync</span>
      </button>
    </div>

    <main class="agent-layout">
      <section class="map-panel" aria-labelledby="map-title">
        <header class="panel-head map-head">
          <div>
            <span class="section-kicker">{{ $t('AGENT PIPELINE') }}</span>
            <h2 id="map-title">{{ $t('Agent Overview') }}</h2>
            <p>{{ allAgents.length }} {{ $t('agents, with live execution status.') }}</p>
          </div>
          <div class="map-legend" :aria-label="$t('Agent Status legend')">
            <span><i class="legend-dot idle"></i>{{ $t('Idle') }}</span>
            <span><i class="legend-dot selected"></i>{{ $t('Scheduled') }}</span>
            <span><i class="legend-dot running"></i>{{ $t('Running') }}</span>
            <span><i class="legend-dot success"></i>{{ $t('Complete') }}</span>
          </div>
        </header>

        <div class="coordinator-node" :class="coordinatorTone">
          <div class="coordinator-icon" aria-hidden="true">
            <span class="material-symbols-outlined">account_tree</span>
          </div>
          <div class="coordinator-copy">
            <span class="node-kicker">{{ $t('ORCHESTRATOR') }}</span>
            <h3>{{ coordinatorNickname }}</h3>
            <p>{{ coordinatorDescription }}</p>
            <small v-if="intentReason" class="intent-reason">{{ $t('Scheduling basis:') }} {{ intentReason }}</small>
          </div>
          <div class="coordinator-state">
            <strong>{{ phaseLabel }}</strong>
            <small>{{ dispatchStatus }}</small>
          </div>
        </div>

        <div class="agent-groups">
          <section v-for="group in agentGroups" :key="group.key" class="agent-group" :class="`group-${group.key}`" :aria-labelledby="`${group.key}-title`">
            <header class="group-head">
              <div class="group-mark" aria-hidden="true">
                <span class="material-symbols-outlined">{{ group.icon }}</span>
              </div>
              <div>
                <h3 :id="`${group.key}-title`">{{ group.title }}</h3>
              </div>
              <span class="group-count">{{ group.agents.length }}</span>
            </header>

            <div class="agent-grid">
              <button
                v-for="agent in group.agents"
                :key="agent.key"
                type="button"
                class="agent-node"
                :class="[agentState(agent).tone, { inspected: activeAgentKey === agent.key }]"
                :aria-pressed="activeAgentKey === agent.key"
                aria-controls="agent-inspector"
                :aria-label="$t('{0}, {1}. Click to view details.', [agent.label, agentState(agent).label])"
                @click="activeAgentKey = agent.key"
              >
                <div class="agent-node-top">
                  <span class="material-symbols-outlined agent-icon" aria-hidden="true">{{ agent.icon }}</span>
                  <span class="agent-signal" :class="agentState(agent).tone" aria-hidden="true"></span>
                  <em>{{ agentState(agent).label }}</em>
                </div>
                <strong>{{ agent.label }}</strong>
                <span class="agent-meta">{{ agentMeta(agent) }}</span>
              </button>
            </div>
          </section>
        </div>
      </section>

      <aside class="feed-panel" aria-labelledby="feed-title">
        <header class="panel-head feed-head">
          <div>
            <span class="section-kicker">{{ $t('LIVE TRACE') }}</span>
            <h2 id="feed-title">{{ $t('Execution trace') }}</h2>
            <p>{{ $t('Live events from the current task.') }}</p>
          </div>
          <span class="event-count" :aria-label="$t('Number of events')">{{ workflowEvents.length }}</span>
        </header>

        <section id="agent-inspector" class="agent-inspector" aria-live="polite">
          <template v-if="focusedAgent">
            <div class="inspector-head">
              <span class="material-symbols-outlined" aria-hidden="true">{{ focusedAgent.icon }}</span>
              <div>
                <span class="node-kicker">{{ $t('FOCUSED AGENT') }}</span>
                <h3>{{ focusedAgent.label }}</h3>
              </div>
              <span class="inspector-state" :class="agentState(focusedAgent).tone">{{ agentState(focusedAgent).label }}</span>
            </div>
            <p>{{ focusedAgent.description }}</p>
            <small>{{ agentMeta(focusedAgent) }}</small>
          </template>
          <template v-else>
            <span class="material-symbols-outlined inspector-empty-icon" aria-hidden="true">touch_app</span>
            <div>
              <h3>{{ $t('Select an agent') }}</h3>
              <p>{{ $t('View responsibilities, status, and recent events.') }}</p>
            </div>
          </template>
        </section>

        <section class="feed-section" aria-labelledby="events-title">
          <header class="feed-section-head">
            <h3 id="events-title">{{ $t('Recent events') }}</h3>
            <span>{{ workflowEvents.length ?$t('Last 8 events') : $t('No events yet') }}</span>
          </header>

          <ol v-if="workflowEvents.length" class="event-list">
            <li v-for="event in workflowEvents.slice(-8).reverse()" :key="event.id" :class="event.tone">
              <span class="event-marker" aria-hidden="true">
                <span class="material-symbols-outlined">{{ eventIcon(event) }}</span>
              </span>
              <div>
                <strong>{{ event.title }}</strong>
                <p>{{ event.summary }}</p>
              </div>
            </li>
          </ol>
          <div v-else class="feed-empty">
            <span class="material-symbols-outlined" aria-hidden="true">timeline</span>
            <p>{{ $t('No collaboration events yet.') }}</p>
          </div>
        </section>

        <div class="agent-metrics" :aria-label="$t('Agent Statistics')">
          <div><strong>{{ allAgents.length }}</strong><span>{{ $t('Available agents') }}</span></div>
          <div><strong>{{ selectedAgentKeys.length }}</strong><span>{{ $t('Initially selected') }}</span></div>
          <div><strong>{{ completedAgentCount }}</strong><span>{{ $t('Completed') }}</span></div>
        </div>
      </aside>
    </main>
  </section>
</template>

<script setup>
import { t } from '@/locales'
import { computed, ref } from 'vue'
import { DEFAULT_COORDINATOR_NICKNAME, useWorkspaceStore } from '@/stores/workspace'
import { useTaskRuntimeStore } from '@/stores/taskRuntime'
import { sanitizeDisplayText } from '@/utils/format'

const workspace = useWorkspaceStore()
const taskRuntime = useTaskRuntimeStore()
const command = ref('')
const activeAgentKey = ref('')
const starting = ref(false)
const cancellationPending = ref(false)
const actionError = ref('')
let failedTaskSubmission = null

const agentGroups = [
  {
    key: 'context',
    title: t("Context and answers"),
    description: t("Understand the question, read the learning context, and prepare an answer."),
    icon: 'hub',
    agents: [
      { key: 'textReply', label: t("Q&A agent"), description: t("Answer questions and explain key concepts."), icon: 'question_answer' },
      { key: 'profileUpdate', label: t("Learner profile agent"), description: t("Update the current learner profile."), icon: 'person_search', fixed: true },
      { key: 'learningPath', label: t("Learning path agent"), description: t("Organize staged learning paths."), icon: 'route', fixed: true }
    ]
  },
  {
    key: 'creation',
    title: t("Content generation experts"),
    description: t("Generate different types of learning content and media resources according to intent."),
    icon: 'auto_awesome',
    agents: [
      { key: 'docGen', label: t("Document generation agent"), description: t("Generate structured learning documents."), icon: 'description' },
      { key: 'quizGen', label: t("Quiz generation agent"), description: t("Generate practice and test questions."), icon: 'quiz' },
      { key: 'mindmapGen', label: t("Mind map agent"), description: t("Organize knowledge structures and connections."), icon: 'account_tree' },
      { key: 'codeGen', label: t("Code example agent"), description: t("Generate readable code examples."), icon: 'code' },
      { key: 'readingExpand', label: t("Further reading agent"), description: t("Provide supplementary reading materials."), icon: 'menu_book' },
      { key: 'imageGen', label: t("Image generation agent"), description: t("Generate educational images and illustrations."), icon: 'image' },
      { key: 'videoGen', label: t("Video generation agent"), description: t("Generate teaching videos."), icon: 'movie' },
      { key: 'animationGen', label: t("Animation generation agent"), description: t("Generate interactive teaching animations."), icon: 'animation' }
    ]
  },
  {
    key: 'delivery',
    title: t("Quality and delivery"),
    description: t("Review results, handle revisions, and organize the final resource order."),
    icon: 'fact_check',
    agents: [
      { key: 'qualityReview', label: t("Quality review agent"), description: t("Review content quality and suitability for learning."), icon: 'verified', fixed: true },
      { key: 'resourcePlanner', label: t("Resource planning agent"), description: t("Recommend a resource order and explain the choices."), icon: 'format_list_numbered', fixed: true }
    ]
  }
]

const phaseMeta = {
  START: t("Establishing connection"),
  PROFILE_LOADED: t("Reading learning context"),
  PROFILE_UPDATED: t("Preparing agent collaboration"),
  INTENT_ANALYZED: t("Task intent analyzed"),
  DISPATCHING: t("Dispatching agent tasks"),
  AGENTS_DONE: t("Content generation completed"),
  QUALITY_REVIEWING: t("Quality review in progress"),
  QUALITY_CORRECTING: t("Revising resources"),
  QUALITY_REVIEWED: t("Quality review completed"),
  LEARNING_PATH_PLANNING: t("Planning the learning path"),
  LEARNING_PATH_READY: t("Learning path is ready"),
  LEARNING_PATH_SKIPPED: t("Learning path skipped"),
  RESOURCE_PLANNING: t("Arranging learning resources"),
  RESOURCE_PLAN_READY: t("Resource plan ready"),
  RESOURCE_PLAN_SKIPPED: t("Resource planning skipped"),
  DONE: t("Collaboration completed"),
  FAILED: t("Collaboration failed")
}

const allAgents = computed(() => agentGroups.flatMap(group => group.agents))
const coordinatorNickname = computed(() => workspace.state.coordinatorNickname || DEFAULT_COORDINATOR_NICKNAME)
const currentTask = computed(() => taskRuntime.taskForSession(workspace.state.activeSessionId))
const currentPhase = computed(() => currentTask.value?.currentPhase || '')
const selectedAgentKeys = computed(() => currentTask.value?.selectedAgents || [])
const progressByAgent = computed(() => currentTask.value?.progressByAgent || {})
const workflowEvents = computed(() => (currentTask.value?.events || []).map(describeWorkflowEvent).filter(Boolean))
const profileUpdated = computed(() => currentPhase.value === 'PROFILE_UPDATED' || (currentTask.value?.events || []).some(event => event.eventName === 'phase' && phaseValue(event.payload) === 'PROFILE_UPDATED'))
const intentReason = computed(() => {
  if (currentTask.value?.intentReason) return sanitizeDisplayText(currentTask.value.intentReason)
  const event = [...(currentTask.value?.events || [])].reverse().find(item => item.eventName === 'intent')
  return textValue(event?.payload?.recommendReason || event?.payload?.reason)
})
const focusedAgent = computed(() => activeAgentKey.value ? allAgents.value.find(agent => agent.key === activeAgentKey.value) || null : null)
const runStatus = computed(() => runtimeStatus(currentTask.value))
const isCancelling = computed(() => String(currentTask.value?.status || '').toUpperCase() === 'CANCELLING')
const canCancel = computed(() => isActiveTask(currentTask.value) && !isCancelling.value)
const dispatching = computed(() => starting.value || cancellationPending.value || canCancel.value)
const completedAgentCount = computed(() => allAgents.value.filter(agent => agentState(agent).tone === 'success').length)
const phaseLabel = computed(() => phaseMeta[currentPhase.value] || ({
  reconnecting: t("Resuming task connection"),
  cancelling: t("Canceling this round of collaboration"),
  error: t("This round of collaboration failed"),
  cancelled: t("This round of collaboration has been cancelled."),
  success: t("This round of collaboration has been completed"),
  running: t("Waiting for agent updates")
}[runStatus.value] || t("Waiting for a task")))
const dispatchStatus = computed(() => ({
  reconnecting: t("Reconnecting"),
  cancelling: t("Canceling"),
  error: t("Needs attention"),
  cancelled: t("Canceled"),
  success: t("Completed"),
  running: t("Running")
}[runStatus.value] || t("Idle")))
const coordinatorTone = computed(() => ({ reconnecting: 'reconnecting', cancelling: 'cancelling', error: 'error', cancelled: 'cancelled', success: 'success', running: 'running' }[runStatus.value] || 'idle'))
const statusTitle = computed(() => ({
  reconnecting: t("Task connection is being restored"),
  cancelling: t("Canceling this round of collaboration"),
  error: t("This task needs attention"),
  cancelled: t("This round of collaboration has been cancelled."),
  success: t("This round of collaboration has been completed"),
  running: t("Agents collaborating")
}[runStatus.value] || t("No tasks in this session")))
const activeSessionLabel = computed(() => {
  if (currentTask.value) return t("Task {0} · session {1}", [currentTask.value.taskId.slice(0, 8), currentTask.value.sessionId.slice(0, 8)])
  return workspace.state.activeSessionId ?t("Current session {0}", [workspace.state.activeSessionId.slice(0, 8)]) : t("A session will be automatically created after submitting the task")
})
const coordinatorDescription = computed(() => {
  if (runStatus.value === 'reconnecting') return t("Task status is unchanged. Event updates will resume when the connection is restored.")
  if (runStatus.value === 'cancelling') return t("Cancellation requested. Waiting for the active agents to stop.")
  if (runStatus.value === 'error') return textValue(currentTask.value?.error || actionError.value, t("The server has not completed this round of tasks."))
  if (runStatus.value === 'cancelled') return t("The server confirmed cancellation. Earlier events remain in the execution trace.")
  if (runStatus.value === 'running') return phaseMeta[currentPhase.value] || t("Waiting for collaboration updates from the server.")
  if (runStatus.value === 'success') return t("Agent collaboration completed. The execution trace retains all received events.")
  return t("{0} will select suitable specialists when you submit a task.", [coordinatorNickname.value])
})
const runtimeNotice = computed(() => {
  if (actionError.value) return { tone: 'error', icon: 'error', title: t("Operation not completed"), message: textValue(actionError.value), retryable: false }
  if (!currentTask.value) return { tone: 'idle', icon: 'hourglass_empty', title: t("No tasks in this session"), message: t("Live events will appear here after a task starts."), retryable: false }
  if (runStatus.value === 'reconnecting') return { tone: 'reconnecting', icon: 'sync_problem', title: t("Connection interrupted; task status unchanged"), message: textValue(taskRuntime.state.lastConnectionError, t("Restoring the connection automatically.")), retryable: true }
  if (runStatus.value === 'cancelling') return { tone: 'cancelling', icon: 'pending_actions', title: t("Canceling task"), message: t("Cancellation requested. Waiting for confirmation from the server."), retryable: false }
  if (runStatus.value === 'error') return { tone: 'error', icon: 'error', title: t("Task execution failed"), message: textValue(currentTask.value.error, t("The server returned a failure status.")), retryable: false }
  if (runStatus.value === 'cancelled') return { tone: 'cancelled', icon: 'cancel', title: t("Task canceled"), message: t("The execution trace remains available for review."), retryable: false }
  return null
})

function agentState(agent) {
  const progress = progressByAgent.value[agent.key]
  const selected = selectedAgentKeys.value.includes(agent.key)
  const status = String(progress?.status || '').toLowerCase()

  if (status.includes('fail') || status === 'error') return { label: t("Needs attention"), tone: 'error' }
  if (['completed', 'revised', 'corrected', 'done', 'success'].includes(status)) return { label: t("Completed"), tone: 'success' }
  if (['running', 'generating', 'processing', 'revising', 'in_progress'].includes(status)) {
    return runStatus.value === 'cancelled' ? { label: t("Aborted"), tone: 'cancelled' } : { label: t("Running"), tone: 'running' }
  }

  if (agent.key === 'profileUpdate') {
    if (currentPhase.value === 'PROFILE_LOADED') return { label: t("Updating"), tone: 'running' }
    if (profileUpdated.value) return { label: t("Updated"), tone: 'success' }
  }

  if (selected) return { label: t("Scheduled"), tone: 'selected' }
  if (agent.fixed) return { label: t("Automatic"), tone: 'fixed' }
  return { label: t("Idle"), tone: 'idle' }
}

function agentMeta(agent) {
  const progress = progressByAgent.value[agent.key]
  if (progress?.durationMs != null) return t("Duration: {0}", [formatDuration(progress.durationMs)])
  if (agentState(agent).tone === 'fixed') return t("Automatic post-processing")
  if (selectedAgentKeys.value.includes(agent.key)) return t("Selected for this task")
  return t("Waiting to be called")
}

function groupSummary(group) {
  const active = group.agents.filter(agent => ['selected', 'running', 'success', 'error'].includes(agentState(agent).tone)).length
  return active ?t("Agents with status updates: {0}", [active]) : t("Idle agents: {0}", [group.agents.length])
}

function formatDuration(value) {
  const duration = Number(value)
  if (!Number.isFinite(duration)) return t("Unknown")
  if (duration < 1000) return `${duration}ms`
  return `${(duration / 1000).toFixed(1)}s`
}

function agentDisplayName(key, fallback = '') {
  const aliases = {
    dispatcher: coordinatorNickname.value,
    coordinator: coordinatorNickname.value,
    orchestrator: coordinatorNickname.value,
    selectedAgents: t("Specialist agents"),
    finalRecommendation: t("Final recommendations")
  }
  return sanitizeDisplayText(allAgents.value.find(agent => agent.key === key)?.label || aliases[key] || fallback || key || t("Unnamed Agent"))
}

function textValue(value, fallback = '') {
  const text = String(value ??'').trim()
  return sanitizeDisplayText(text || fallback)
}

function describeWorkflowEvent(event) {
  const eventName = event.eventName
  const payload = event.payload
  let title = ''
  let summary = ''
  let tone = 'running'

  if (eventName === 'phase') {
    const phase = phaseValue(payload)
    if (!phase || phase === 'START') return null
    title = phaseMeta[phase] || phase
    summary = t("The server has entered this stage.")
  } else if (eventName === 'intent' && payload && typeof payload === 'object') {
    title = t("{0} completed intent analysis", [coordinatorNickname.value])
    summary = textValue(payload.recommendReason, textValue(payload.intent, t("Completed task intent analysis.")))
  } else if (eventName === 'selectedAgents') {
    const agents = Array.isArray(payload)
      ? payload
      : Array.isArray(payload?.selectedAgents)
        ? payload.selectedAgents
        : Array.isArray(payload?.agents)
          ? payload.agents
          : []
    title = t("{0} completed dispatch", [coordinatorNickname.value])
    summary = t("Initially selected agents: {0}.", [agents.length])
  } else if (eventName === 'agentProgress' && payload && typeof payload === 'object') {
    const status = String(payload.status || '').toLowerCase()
    const name = agentDisplayName(payload.agentName || payload.agent || payload.name)
    title = `${name}: ${['completed', 'done', 'success', 'revised', 'corrected'].includes(status) ?t("Completed") : status.includes('fail') || status === 'error' ?t("Failed") : t("Status update")}`
    summary = textValue(payload.message || payload.summary || payload.stage, t("Server status: {0}", [textValue(payload.status, 'updated')]))
    if (['completed', 'done', 'success', 'revised', 'corrected'].includes(status)) tone = 'success'
    if (status.includes('fail') || status === 'error') tone = 'error'
  } else if (eventName === 'agentMessage' && payload && typeof payload === 'object') {
    title = `${agentDisplayName(payload.fromAgent, payload.fromDisplayName)} -> ${agentDisplayName(payload.toAgent, payload.toDisplayName)}`
    summary = textValue(payload.summary, textValue(payload.type, t("Agent handoff completed.")))
  } else if (eventName === 'review' && payload && typeof payload === 'object') {
    const passed = payload.passed === true || String(payload.passed).toLowerCase() === 'true'
    title = passed ?t("Quality review passed") : t("Quality review needs attention")
    const score = payload.score == null ?'' : t("Rating {0}", [payload.score])
    summary = [score, textValue(payload.decision, passed ?t("Resources are ready for the next stage.") : t("The resource needs revision or must be skipped."))].filter(Boolean).join(', ')
    tone = passed ?'success' : 'error'
  } else if (eventName === 'revisionStart') {
    title = t("Start revising resources")
    summary = textValue(payload?.reason || payload?.revisionPrompt, t("The quality reviewer has issued a revision request."))
  } else if (eventName === 'revisionDone') {
    title = t("Resource revision completed")
    summary = textValue(payload?.summary || payload?.status, t("The revision results have been sent back for quality review."))
    tone = 'success'
  } else if (eventName === 'resource' || eventName === 'revisionResource') {
    title = eventName === 'revisionResource' ?t("The revised resource has been produced") : t("Learning resources have been produced")
    summary = textValue(payload?.title || payload?.displayName || payload?.resourceType, t("The resource has been submitted for quality review."))
  } else if (eventName === 'learningPath') {
    title = t("The learning path has been organized")
    summary = payload?.stageCount == null ?t("The subsequent learning sequence has been sorted out.") : t("Organized {0} learning stages.", [payload.stageCount])
    tone = 'success'
  } else if (eventName === 'resourcePlan') {
    title = t("Learning resources have been organized")
    summary = payload?.orderedCount == null ?t("A recommended learning resource order is ready.") : t("Resources in the recommended order: {0}.", [payload.orderedCount])
    tone = 'success'
  } else if (eventName === 'finalRecommendations') {
    title = t("Final learning recommendations have been formed")
    summary = textValue(payload?.nextBestAction, t("The next learning action is ready."))
    tone = 'success'
  } else if (eventName === 'done') {
    title = t("Task completed")
    summary = t("The server has sent the completion event of this round.")
    tone = 'success'
  } else if (eventName === 'error') {
    title = t("This round of collaboration failed")
    summary = textValue(payload?.message || payload, t("The server returned an unnamed error."))
    tone = 'error'
  }

  if (!title) return null
  return {
    ...event,
    title,
    summary,
    tone
  }
}

function eventIcon(event) {
  if (event.tone === 'error') return 'error'
  if (event.tone === 'success') return 'check_circle'
  return 'arrow_forward'
}

async function dispatchCommand() {
  const text = command.value.trim()
  if (!text || dispatching.value) return

  starting.value = true
  actionError.value = ''
  let signature = ''
  let clientRequestId = ''
  try {
    if (!workspace.state.activeSessionId) await workspace.createSessionInActiveProject()
    const sessionId = workspace.state.activeSessionId
    if (!sessionId) throw new Error(t("Unable to create a learning session. Refresh and try again."))
    signature = JSON.stringify([sessionId, text])
    clientRequestId = failedTaskSubmission?.signature === signature
      ? failedTaskSubmission.clientRequestId
      : createClientRequestId()
    await taskRuntime.startTask({ message: text, sessionId, clientRequestId })
    failedTaskSubmission = null
    command.value = ''
  } catch (error) {
    if (signature && clientRequestId) failedTaskSubmission = { signature, clientRequestId }
    actionError.value = error?.message || t("Unable to create scheduled task.")
  } finally {
    starting.value = false
  }
}

async function cancelCurrentTask() {
  if (!currentTask.value || cancellationPending.value || isCancelling.value) return
  cancellationPending.value = true
  actionError.value = ''
  try {
    await taskRuntime.cancelTask(currentTask.value.taskId)
  } catch (error) {
    actionError.value = error?.message || t("Failed to cancel the task. Please try again later.")
  } finally {
    cancellationPending.value = false
  }
}

async function retryNow() {
  actionError.value = ''
  if (currentTask.value?.taskId) await taskRuntime.pollTask(currentTask.value.taskId)
  else await taskRuntime.refreshActiveTasks(workspace.state.activeSessionId)
}

function clearCommand() {
  command.value = ''
  actionError.value = ''
}

function runtimeStatus(task) {
  if ((task?.connectionStatus === 'reconnecting' && isActiveTask(task)) || (!task && taskRuntime.state.connectionStatus === 'reconnecting')) return 'reconnecting'
  const status = String(task?.status || '').toUpperCase()
  if (status === 'CANCELLING') return 'cancelling'
  if (['FAILED', 'ERROR'].includes(status)) return 'error'
  if (['CANCELLED', 'CANCELED'].includes(status)) return 'cancelled'
  if (['SUCCEEDED', 'COMPLETED', 'SUCCESS', 'DONE'].includes(status)) return 'success'
  if (isActiveTask(task)) return 'running'
  return 'idle'
}

function createClientRequestId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') return crypto.randomUUID()
  return `dispatch-${Date.now()}-${Math.random().toString(16).slice(2)}`
}

function isActiveTask(task) {
  return ['CREATED', 'ACCEPTED', 'PENDING', 'QUEUED', 'RUNNING', 'PROCESSING', 'IN_PROGRESS', 'CANCELLING']
    .includes(String(task?.status || '').toUpperCase())
}

function phaseValue(payload) {
  return textValue(payload?.phase || payload?.currentPhase || payload)
}
</script>

<style scoped>
.agent-page {
  max-width: 1480px;
  display: grid;
  gap: 16px;
  margin: 0 auto;
}

.agent-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
}

.agent-kicker,
.section-kicker,
.node-kicker {
  display: block;
  color: var(--primary);
  font-size: 10px;
  font-weight: 800;
  line-height: 15px;
}

.agent-header h1 {
  margin: 3px 0 0;
  color: var(--on-surface);
  font-size: 32px;
  line-height: 40px;
}

.agent-header p {
  margin: 6px 0 0;
  color: var(--on-surface-variant);
  font-size: 14px;
  line-height: 21px;
}

.header-status {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 190px;
  padding: 10px 0 9px 14px;
  border-left: 1px solid var(--outline-variant);
}

.status-dot,
.agent-signal {
  flex: 0 0 auto;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--outline-variant);
}

.status-dot.running,
.agent-signal.running { background: var(--primary); }
.status-dot.success,
.agent-signal.success { background: var(--success); }
.status-dot.error,
.agent-signal.error { background: var(--error); }
.status-dot.reconnecting,
.agent-signal.reconnecting,
.status-dot.cancelling,
.agent-signal.cancelling { background: var(--warning); }
.status-dot.cancelled,
.agent-signal.cancelled { background: var(--outline); }
.agent-signal.selected { background: var(--secondary); }
.agent-signal.fixed { background: var(--warning); }

.header-status strong,
.header-status small { display: block; }
.header-status strong { color: var(--on-surface); font-size: 13px; line-height: 18px; }
.header-status small { margin-top: 2px; color: var(--outline); font-size: 11px; line-height: 16px; }

.agent-command {
  min-width: 0;
  display: grid;
  grid-template-columns: auto minmax(160px, 1fr) auto auto auto;
  align-items: center;
  gap: 10px;
  min-height: 58px;
  padding: 8px 10px;
  border: 1px solid var(--outline-variant);
  border-radius: 8px;
  background: var(--surface-container-lowest);
  box-shadow: var(--shadow-soft);
}

.command-icon { color: var(--primary); font-size: 20px; }
.agent-command input {
  width: 100%;
  min-width: 0;
  min-height: 40px;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--on-surface);
  font: inherit;
  font-size: 14px;
}

.agent-command input::placeholder { color: var(--outline); }
.agent-command input:focus-visible { box-shadow: 0 2px 0 var(--primary); }
.command-context { color: var(--outline); font-size: 11px; line-height: 16px; white-space: nowrap; }
.command-clear,
.command-submit,
.command-cancel {
  min-height: 40px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  border-radius: 6px;
  padding: 0 10px;
  font: inherit;
  font-size: 12px;
  font-weight: 800;
  cursor: pointer;
}

.command-clear { width: 40px; border: 1px solid var(--outline-variant); background: transparent; color: var(--outline); }
.command-clear:hover:not(:disabled) { border-color: var(--primary); color: var(--primary); }
.command-submit { border: 1px solid var(--primary); background: var(--primary); color: var(--on-primary); }
.command-submit:hover:not(:disabled) { background: #0035b9; }
.command-cancel { border: 1px solid rgba(186, 26, 26, .35); background: var(--error-container); color: var(--error); }
.command-cancel:hover:not(:disabled) { border-color: var(--error); }
.command-clear:disabled,
.command-submit:disabled,
.command-cancel:disabled { cursor: not-allowed; opacity: .5; }
.command-clear .material-symbols-outlined,
.command-submit .material-symbols-outlined,
.command-cancel .material-symbols-outlined { font-size: 18px; }

.runtime-notice {
  min-width: 0;
  display: flex;
  align-items: flex-start;
  gap: 9px;
  padding: 11px 12px;
  border: 1px solid var(--outline-variant);
  background: var(--surface-container-low);
  color: var(--on-surface-variant);
}
.runtime-notice > .material-symbols-outlined { flex: 0 0 auto; margin-top: 1px; color: var(--primary); font-size: 19px; }
.runtime-notice > div { min-width: 0; flex: 1; }
.runtime-notice strong,
.runtime-notice p { display: block; margin: 0; }
.runtime-notice strong { color: var(--on-surface); font-size: 12px; line-height: 17px; }
.runtime-notice p { margin-top: 2px; color: var(--on-surface-variant); font-size: 11px; line-height: 16px; }
.runtime-notice button { width: 32px; height: 32px; display: grid; place-items: center; border: 1px solid var(--outline-variant); background: transparent; color: var(--primary); cursor: pointer; }
.runtime-notice button:hover { border-color: var(--primary); }
.runtime-notice button:focus-visible { outline: 3px solid var(--secondary); outline-offset: 2px; }
.runtime-notice.error { border-color: rgba(186, 26, 26, .3); background: var(--error-container); }
.runtime-notice.error > .material-symbols-outlined { color: var(--error); }
.runtime-notice.reconnecting,
.runtime-notice.cancelling { border-color: rgba(138, 89, 0, .3); }
.runtime-notice.reconnecting > .material-symbols-outlined,
.runtime-notice.cancelling > .material-symbols-outlined { color: var(--warning); }
.runtime-notice.cancelled { border-color: var(--outline-variant); }

.agent-layout {
  min-width: 0;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 16px;
  align-items: start;
}

.map-panel,
.feed-panel {
  min-width: 0;
  border: 1px solid var(--outline-variant);
  border-radius: 8px;
  background: var(--surface-container-lowest);
  box-shadow: var(--shadow-soft);
}

.map-panel { padding: 22px; }
.feed-panel { position: sticky; top: 20px; padding: 18px; }
.panel-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }
.panel-head h2 { margin: 3px 0 0; color: var(--on-surface); font-size: 21px; line-height: 27px; }
.panel-head p { margin: 5px 0 0; color: var(--outline); font-size: 11px; line-height: 17px; }

.map-legend {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px 12px;
  color: var(--outline);
  font-size: 10px;
  line-height: 16px;
}

.map-legend span { display: inline-flex; align-items: center; gap: 4px; }
.legend-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--outline-variant); }
.legend-dot.selected { background: var(--secondary); }
.legend-dot.running { background: var(--primary); }
.legend-dot.success { background: var(--success); }

.coordinator-node {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  margin-top: 20px;
  padding: 14px;
  border: 1px solid rgba(0, 40, 142, .2);
  border-left: 4px solid var(--primary);
  background: var(--surface-container-low);
}

.coordinator-node.success { border-left-color: var(--success); }
.coordinator-node.error { border-left-color: var(--error); }
.coordinator-node.reconnecting,
.coordinator-node.cancelling { border-left-color: var(--warning); }
.coordinator-node.cancelled { border-left-color: var(--outline); }
.coordinator-icon { width: 40px; height: 40px; display: grid; place-items: center; background: var(--primary); color: var(--on-primary); }
.coordinator-node.success .coordinator-icon { background: var(--success); }
.coordinator-node.error .coordinator-icon { background: var(--error); }
.coordinator-node.reconnecting .coordinator-icon,
.coordinator-node.cancelling .coordinator-icon { background: var(--warning); }
.coordinator-node.cancelled .coordinator-icon { background: var(--outline); }
.coordinator-icon .material-symbols-outlined { font-size: 22px; }
.coordinator-copy { min-width: 0; }
.coordinator-copy h3 { margin: 1px 0 0; overflow-wrap: anywhere; color: var(--on-surface); font-size: 16px; line-height: 22px; }
.coordinator-copy p { margin: 3px 0 0; overflow: hidden; color: var(--on-surface-variant); font-size: 12px; line-height: 18px; text-overflow: ellipsis; white-space: nowrap; }
.coordinator-copy .intent-reason { display: block; margin-top: 4px; overflow: hidden; color: var(--primary); font-size: 10px; line-height: 15px; text-overflow: ellipsis; white-space: nowrap; }
.coordinator-state { min-width: 104px; padding-left: 12px; border-left: 1px solid var(--outline-variant); text-align: right; }
.coordinator-state strong,
.coordinator-state small { display: block; }
.coordinator-state strong { color: var(--on-surface); font-size: 11px; line-height: 16px; }
.coordinator-state small { margin-top: 3px; color: var(--outline); font-size: 10px; line-height: 15px; }
.coordinator-node.running .coordinator-state strong { color: var(--primary); }
.coordinator-node.success .coordinator-state strong { color: var(--success); }
.coordinator-node.error .coordinator-state strong { color: var(--error); }
.coordinator-node.reconnecting .coordinator-state strong,
.coordinator-node.cancelling .coordinator-state strong { color: var(--warning); }
.coordinator-node.cancelled .coordinator-state strong { color: var(--outline); }

.agent-groups { display: grid; gap: 20px; }
.agent-group { padding-top: 16px; border-top: 1px solid var(--outline-variant); }
.group-head { display: grid; grid-template-columns: auto minmax(0, 1fr) auto; align-items: center; gap: 9px; margin-bottom: 10px; }
.group-mark { width: 30px; height: 30px; display: grid; place-items: center; border: 1px solid var(--outline-variant); color: var(--primary); }
.group-mark .material-symbols-outlined { font-size: 17px; }
.group-head h3 { margin: 0; color: var(--on-surface); font-size: 13px; line-height: 18px; }
.group-head p { margin: 2px 0 0; color: var(--outline); font-size: 10px; line-height: 15px; }
.group-count { min-width: 24px; color: var(--outline); font-size: 12px; font-weight: 800; text-align: right; }
.agent-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; }
.group-creation .agent-grid { grid-template-columns: repeat(4, minmax(0, 1fr)); }

.agent-node {
  min-width: 0;
  min-height: 92px;
  display: grid;
  align-content: start;
  gap: 3px;
  padding: 10px;
  border: 1px solid var(--outline-variant);
  border-radius: 6px;
  background: transparent;
  color: var(--on-surface);
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: transform 240ms ease, opacity 240ms ease;
}

.agent-node:hover { border-color: var(--primary); background: var(--primary-fixed); transform: translateY(-1px); }
.agent-node.inspected { border-color: var(--primary); box-shadow: inset 3px 0 var(--primary); }
.agent-node.selected { border-color: rgba(0, 95, 158, .5); background: rgba(0, 95, 158, .04); }
.agent-node.running { border-color: rgba(0, 40, 142, .55); background: rgba(0, 40, 142, .06); }
.agent-node.success { border-color: rgba(47, 133, 90, .4); }
.agent-node.error { border-color: rgba(186, 26, 26, .45); background: var(--error-container); }
.agent-node.cancelled { border-color: var(--outline-variant); background: var(--surface-container-low); }
.agent-node.fixed { border-style: dashed; }
.agent-node-top { min-width: 0; display: flex; align-items: center; gap: 6px; }
.agent-icon { color: var(--outline); font-size: 17px; }
.agent-node.running .agent-icon { color: var(--primary); }
.agent-node.success .agent-icon { color: var(--success); }
.agent-node.error .agent-icon { color: var(--error); }
.agent-node.cancelled .agent-icon { color: var(--outline); }
.agent-node-top em { margin-left: auto; color: var(--outline); font-size: 9px; font-style: normal; font-weight: 800; line-height: 14px; }
.agent-node.selected .agent-node-top em { color: var(--secondary); }
.agent-node.running .agent-node-top em { color: var(--primary); }
.agent-node.success .agent-node-top em { color: var(--success); }
.agent-node.error .agent-node-top em { color: var(--error); }
.agent-node.fixed .agent-node-top em { color: var(--warning); }
.agent-node > strong { overflow: hidden; color: var(--on-surface); font-size: 12px; line-height: 17px; text-overflow: ellipsis; white-space: nowrap; }
.agent-node > small { overflow: hidden; color: var(--on-surface-variant); font-size: 10px; line-height: 15px; text-overflow: ellipsis; white-space: nowrap; }
.agent-meta { color: var(--outline); font-size: 9px; line-height: 14px; }

.event-count { min-width: 28px; padding: 4px 7px; border-radius: 999px; background: var(--primary-fixed); color: var(--primary); font-size: 11px; font-weight: 800; text-align: center; }
.agent-inspector { margin-top: 18px; padding: 14px 0; border-top: 1px solid var(--outline-variant); border-bottom: 1px solid var(--outline-variant); }
.inspector-head { display: grid; grid-template-columns: auto minmax(0, 1fr) auto; align-items: center; gap: 9px; }
.inspector-head > .material-symbols-outlined { color: var(--primary); font-size: 20px; }
.inspector-head h3 { margin: 1px 0 0; color: var(--on-surface); font-size: 14px; line-height: 19px; }
.inspector-state { color: var(--outline); font-size: 10px; font-weight: 800; }
.inspector-state.selected { color: var(--secondary); }
.inspector-state.running { color: var(--primary); }
.inspector-state.success { color: var(--success); }
.inspector-state.error { color: var(--error); }
.inspector-state.reconnecting { color: var(--warning); }
.inspector-state.cancelled { color: var(--outline); }
.agent-inspector > p { margin: 8px 0 0; color: var(--on-surface-variant); font-size: 12px; line-height: 18px; }
.agent-inspector > small { display: block; margin-top: 4px; color: var(--outline); font-size: 10px; line-height: 15px; }
.inspector-empty-icon { float: left; margin: 2px 9px 20px 0; color: var(--primary); font-size: 20px; }
.agent-inspector h3 { margin: 0; color: var(--on-surface); font-size: 13px; line-height: 18px; }
.agent-inspector div p { margin: 3px 0 0; color: var(--on-surface-variant); font-size: 11px; line-height: 17px; }

.feed-section { padding-top: 16px; }
.feed-section-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.feed-section-head h3 { margin: 0; color: var(--on-surface); font-size: 13px; line-height: 18px; }
.feed-section-head span { color: var(--outline); font-size: 10px; line-height: 15px; }
.event-list { display: grid; gap: 11px; max-height: 410px; margin: 12px 0 0; padding: 0; overflow-y: auto; list-style: none; }
.event-list li { display: grid; grid-template-columns: 24px minmax(0, 1fr); gap: 8px; align-items: start; }
.event-marker { width: 24px; height: 24px; display: grid; place-items: center; border: 1px solid var(--outline-variant); border-radius: 50%; color: var(--primary); }
.event-marker .material-symbols-outlined { font-size: 14px; }
.event-list li.success .event-marker { border-color: rgba(47, 133, 90, .35); color: var(--success); }
.event-list li.error .event-marker { border-color: rgba(186, 26, 26, .35); color: var(--error); }
.event-list strong,
.event-list p { display: block; margin: 0; }
.event-list strong { color: var(--on-surface); font-size: 11px; line-height: 16px; }
.event-list p { margin-top: 1px; color: var(--on-surface-variant); font-size: 10px; line-height: 15px; }
.feed-empty { display: flex; align-items: flex-start; gap: 8px; margin-top: 12px; padding: 11px; background: var(--surface-container-low); color: var(--on-surface-variant); }
.feed-empty .material-symbols-outlined { flex: 0 0 auto; color: var(--primary); font-size: 18px; }
.feed-empty p { margin: 0; font-size: 11px; line-height: 17px; }

.agent-metrics { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 1px; margin-top: 18px; border: 1px solid var(--outline-variant); background: var(--outline-variant); }
.agent-metrics div { padding: 9px 7px; background: var(--surface-container-low); text-align: center; }
.agent-metrics strong,
.agent-metrics span { display: block; }
.agent-metrics strong { color: var(--on-surface); font-size: 18px; line-height: 22px; }
.agent-metrics span { margin-top: 2px; color: var(--outline); font-size: 10px; line-height: 15px; }

.sr-only { position: absolute; width: 1px; height: 1px; margin: -1px; padding: 0; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }
.agent-node:focus-visible,
.command-clear:focus-visible,
.command-submit:focus-visible,
.agent-command input:focus-visible { outline: 3px solid var(--secondary); outline-offset: 2px; }

@media (max-width: 1180px) {
  .agent-layout { grid-template-columns: 1fr; }
  .feed-panel { position: static; }
}

@media (max-width: 760px) {
  .agent-header { align-items: flex-start; flex-direction: column; gap: 12px; }
  .header-status { width: 100%; min-width: 0; padding-left: 0; border-left: 0; }
  .agent-command { grid-template-columns: auto minmax(0, 1fr) auto; }
  .command-context { grid-column: 2 / -1; grid-row: 2; }
  .command-submit { grid-column: 1 / -1; }
  .map-panel,
  .feed-panel { padding: 16px; }
  .panel-head { align-items: flex-start; flex-direction: column; }
  .map-legend { justify-content: flex-start; }
  .group-creation .agent-grid,
  .agent-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

@media (max-width: 460px) {
  .agent-header h1 { font-size: 28px; line-height: 35px; }
  .agent-command { grid-template-columns: auto minmax(0, 1fr) auto; }
  .group-creation .agent-grid,
  .agent-grid { grid-template-columns: 1fr; }
  .coordinator-node { grid-template-columns: auto minmax(0, 1fr); }
  .coordinator-state { grid-column: 1 / -1; min-width: 0; padding: 8px 0 0; border-top: 1px solid var(--outline-variant); border-left: 0; text-align: left; }
  .coordinator-state small { display: inline; margin-left: 6px; }
}

@media (prefers-reduced-motion: reduce) {
  *,
  *::before,
  *::after {
    animation-duration: .01ms !important;
    animation-iteration-count: 1 !important;
    scroll-behavior: auto !important;
    transition-duration: .01ms !important;
  }
}
</style>
