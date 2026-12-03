<template>
  <div class="app-container edu-chat">
    <!-- Session list on the left -->
    <div class="chat-sidebar">
      <div class="sidebar-header">
        <el-button type="primary" icon="el-icon-plus" size="small" @click="handleNewSession">
          {{ $t('New conversation') }}
        </el-button>
      </div>
      <div class="session-list">
        <div
          v-for="item in sessions"
          :key="item.sessionId"
          :class="['session-item', { active: currentSessionId === item.sessionId }]"
          @click="switchSession(item.sessionId)"
        >
          <div class="session-title">{{ item.title || $t('New dialogue') }}</div>
          <div class="session-meta">
            <span>{{ item.messageCount }} {{ $t('messages') }}</span>
            <el-button
              type="text"
              icon="el-icon-delete"
              size="mini"
              @click.stop="handleDeleteSession(item.sessionId)"
            />
          </div>
        </div>
        <div v-if="sessions.length === 0" class="empty-tip">{{ $t('No sessions yet') }}</div>
      </div>
    </div>

    <!-- Right dialogue area -->
    <div class="chat-main">
      <!-- Message list -->
      <div ref="messageList" class="message-list">
        <!-- Welcome page -->
        <div v-if="messages.length === 0" class="welcome">
          <div class="welcome-icon">🎓</div>
          <h2>{{ $t('Education AI Intelligent Assistant') }}</h2>
          <p>{{ $t('Your study assistant coordinates specialist agents to create personalized learning resources.') }}</p>
          <div class="agent-tags">
            <el-tag v-for="agent in agentList" :key="agent.name" :type="agent.type" size="small">
              {{ agent.icon }} {{ $t(agent.name) }}
            </el-tag>
          </div>
          <div class="quick-actions">
            <el-button size="small" @click="sendQuick($t('Help me explain the binary tree in the data structure'))">{{ $t('Explain binary trees') }}</el-button>
            <el-button size="small" @click="sendQuick($t('Generate a set of SQL Exercises'))">{{ $t('SQL Practice questions') }}</el-button>
            <el-button size="small" @click="sendQuick($t('Draw a mind map of machine learning'))">{{ $t('Machine learning mind map') }}</el-button>
            <el-button size="small" @click="sendQuick($t('Write a Python Bubble sort code example'))">{{ $t('Python Sorting code') }}</el-button>
          </div>
        </div>

        <!-- Message list -->
        <div v-for="(msg, index) in messages" :key="index" :class="['message-item', msg.role]">
          <div class="message-avatar">
            <span v-if="msg.role === 'user'">👤</span>
            <span v-else>🤖</span>
          </div>
          <div class="message-content">
            <!-- User messages -->
            <div v-if="msg.role === 'user'" class="message-text">{{ msg.content }}</div>

            <!-- AI Reply -->
            <template v-else>
              <!-- Agent collaboration process -->
              <div v-if="msg.agentProgress && msg.agentProgress.length > 0" class="agent-workflow">
                <div class="workflow-header">
                  <i class="el-icon-connection"></i>
                  <span>{{ $t('Multi-agent collaboration completed') }}</span>
                  <el-tag size="mini" type="success">{{ $t('Total calls') }} {{ msg.agentProgress.length }} {{ $t('agents') }}</el-tag>
                </div>
                <div class="workflow-steps">
                  <div
                    v-for="(agent, ai) in msg.agentProgress"
                    :key="ai"
                    :class="['step-item', agent.status]"
                  >
                    <div class="step-icon">
                      <i :class="getStepIcon(agent.status)"></i>
                    </div>
                    <div class="step-info">
                      <span class="step-name">{{ $t(agent.displayName) }}</span>
                      <span v-if="agent.durationMs" class="step-time">{{ formatDuration(agent.durationMs) }}</span>
                    </div>
                  </div>
                </div>
              </div>

              <!-- Text reply -->
              <div v-if="msg.content" class="message-text markdown-body" v-html="renderMarkdown(msg.content)"></div>

              <!-- Resource card -->
              <div v-if="msg.resources && msg.resources.length > 0" class="resource-section">
                <div class="resource-title">
                  <i class="el-icon-folder-opened"></i>
                  <span>{{ $t('Generated learning resources') }}</span>
                </div>
                <div class="resource-cards">
                  <div
                    v-for="(res, ri) in msg.resources"
                    :key="ri"
                    class="resource-card"
                    @click="openResource(res)"
                  >
                    <div class="card-icon">{{ getResourceIcon(res.resourceType) }}</div>
                    <div class="card-info">
                      <div class="card-name">{{ res.displayName }}</div>
                      <div class="card-meta">
                        <el-tag size="mini" :type="getResourceTagType(res.resourceType)">
                          {{ getResourceTypeName(res.resourceType) }}
                        </el-tag>
                        <span v-if="res.quality" class="quality">
                          <i class="el-icon-circle-check"></i> {{ $t('Quality') }} {{ (res.quality * 100).toFixed(0) }}%
                        </span>
                      </div>
                    </div>
                    <div class="card-action">
                      <i class="el-icon-arrow-right"></i>
                    </div>
                  </div>
                </div>
              </div>
            </template>
          </div>
        </div>

        <!-- Streaming output -->
        <div v-if="isStreaming" class="message-item assistant streaming">
          <div class="message-avatar">
            <span>🤖</span>
          </div>
          <div class="message-content">
            <!-- Agent working status -->
            <div class="agent-workflow working">
              <div class="workflow-header">
                <i class="el-icon-loading"></i>
                <span>{{ $t('The agent is working...') }}</span>
              </div>

              <!-- Intent analysis -->
              <div v-if="streamingPhase === 'INTENT_ANALYZING'" class="workflow-phase">
                <div class="phase-icon analyzing">
                  <i class="el-icon-search"></i>
                </div>
                <div class="phase-text">{{ $t('is analyzing your problem...') }}</div>
              </div>

              <!-- Selected agent -->
              <div v-if="streamingAgents.length > 0" class="workflow-steps">
                <div
                  v-for="(agent, ai) in streamingAgents"
                  :key="ai"
                  :class="['step-item', agent.status]"
                >
                  <div class="step-icon">
                    <i v-if="agent.status === 'running'" class="el-icon-loading"></i>
                    <i v-else-if="agent.status === 'completed'" class="el-icon-circle-check"></i>
                    <i v-else class="el-icon-time"></i>
                  </div>
                  <div class="step-info">
                    <span class="step-name">{{ $t(agent.displayName) }}</span>
                    <span v-if="agent.status === 'running'" class="step-status">{{ $t('Running...') }}</span>
                    <span v-else-if="agent.status === 'completed'" class="step-status success">{{ $t('Completed') }}</span>
                  </div>
                </div>
              </div>
            </div>

            <!-- Streaming text -->
            <div v-if="streamingText" class="message-text streaming-text markdown-body">
              <div v-html="renderMarkdown(streamingText)"></div>
              <span class="cursor">|</span>
            </div>

            <!-- Generated resources -->
            <div v-if="streamingResources.length > 0" class="resource-section">
              <div class="resource-title">
                <i class="el-icon-folder-opened"></i>
                <span>{{ $t('generated') }} {{ streamingResources.length }} {{ $t('resources') }}</span>
              </div>
              <div class="resource-cards">
                <div
                  v-for="(res, ri) in streamingResources"
                  :key="ri"
                  class="resource-card new"
                  @click="openResource(res)"
                >
                  <div class="card-icon">{{ getResourceIcon(res.resourceType) }}</div>
                  <div class="card-info">
                    <div class="card-name">{{ res.displayName }}</div>
                    <div class="card-meta">
                      <el-tag size="mini" :type="getResourceTagType(res.resourceType)">
                        {{ getResourceTypeName(res.resourceType) }}
                      </el-tag>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Input area -->
      <div class="input-area">
        <div class="input-wrapper">
          <el-input
            v-model="inputMessage"
            type="textarea"
            :rows="2"
            :placeholder="isStreaming ? $t('The agent is working...') : $t('Ask a learning question...')"
            resize="none"
            :disabled="isStreaming"
            @keydown.enter.native.exact="handleSend"
          />
          <el-button
            v-if="speechSupported"
            :class="['mic-btn', { recording: isRecording, processing: isSpeechConnecting && !isRecording }]"
            :type="isRecording ? 'danger' : 'default'"
            :icon="isRecording ? 'el-icon-turn-off-microphone' : 'el-icon-microphone'"
            :loading="isSpeechConnecting"
            :disabled="isStreaming"
            @click="toggleRecording"
          >
            {{ isRecording ? $t('Stop recording') : $t('Voice input') }}
          </el-button>
          <el-button
            class="send-btn"
            type="primary"
            icon="el-icon-s-promotion"
            :loading="isStreaming"
            :disabled="!inputMessage.trim() && !isStreaming"
            @click="handleSend"
          >
            {{ isStreaming ? $t('Processing') : $t('Send') }}
          </el-button>
        </div>
        <div
          v-if="speechStatusText"
          :class="['speech-status', { recording: isRecording, processing: isSpeechConnecting && !isRecording }]"
        >
          <span class="status-dot"></span>
          <span>{{ speechStatusText }}</span>
        </div>
      </div>
    </div>

    <!-- Resource details pop-up window -->
    <el-dialog :title="resourceDialogTitle" :visible.sync="resourceDialogVisible" width="80%" top="5vh" @closed="releaseAnimationFrame">
      <div class="resource-detail" v-loading="resourceDialogLoading">
        <!-- For animation resources iframe Sandbox playback，Avoid direct v-html Inject complete HTML -->
        <div v-if="resourceDialogType === 'animation'" class="detail-animation">
          <iframe
            v-if="animationFrameUrl"
            :src="animationFrameUrl"
            sandbox="allow-scripts"
            frameborder="0"
          ></iframe>
          <el-empty v-else :description="$t('Animation resources currently have no content to play.')" />
        </div>
        <!-- Mind map pictures -->
        <div v-else-if="resourceDialogType === 'mindmap' && isMindmapImageTag(resourceDialogTag)" class="detail-image">
          <img :src="resourceDialogImageSrc || resourceDialogContent" :alt="$t('Mind map')" style="max-width: 100%;" />
        </div>
        <!-- Code type -->
        <div v-else-if="resourceDialogType === 'code'" class="detail-code">
          <pre><code>{{ resourceDialogContent }}</code></pre>
        </div>
        <!-- Other types -->
        <div v-else class="detail-content" v-html="renderMarkdown(resourceDialogContent)"></div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { t } from '@/locales'

import { getSessions, newSession, deleteSession, getConversation, chatStream, transcribeSpeech } from '@/api/edu/agent'
import { fetchAnimationHtml, getResourceDetail } from '@/api/edu/resource'
import { sanitizeHtml } from '@/utils/sanitize'

// Use require Import marked（Compatible webpack 4）
const markedLib = require('marked')
const markedParser = markedLib.marked || markedLib.parse || markedLib

// Configuration marked
const setMarkedOptions = markedParser.setOptions || markedLib.setOptions
if (setMarkedOptions) setMarkedOptions.call(markedParser, {
  breaks: true,
  gfm: true
})

export default {
  name: 'EduChat',
  data() {
    return {
      sessions: [],
      currentSessionId: '',
      messages: [],
      inputMessage: '',
      isRecording: false,
      isSpeechConnecting: false,
      speechSupported: false,
      speechStatusText: '',
      speechChunks: [],
      speechAudioContext: null,
      speechMediaStream: null,
      speechProcessor: null,
      speechSource: null,
      isStreaming: false,
      streamingText: '',
      streamingPhase: '',
      streamingAgents: [],
      streamingResources: [],
      _sseController: null,
      resourceDialogVisible: false,
      resourceDialogTitle: '',
      resourceDialogContent: '',
      resourceDialogImageSrc: '',
      resourceDialogType: '',
      resourceDialogTag: '',
      resourceDialogLoading: false,
      animationFrameUrl: '',
      agentList: [
        { name: 'Text reply', type: '', icon: '💬' },
        { name: 'Document generation', type: 'success', icon: '📄' },
        { name: 'Quiz generation', type: 'warning', icon: '📝' },
        { name: 'Mind map', type: 'danger', icon: '🧠' },
        { name: 'Code examples', type: 'info', icon: '💻' }
      ]
    }
  },
  created() {
    this.speechSupported = this.checkSpeechSupport()
    this.loadSessions()
  },
  beforeDestroy() {
    this.closeSSE()
    this.stopRecording({ keepText: true })
  },
  methods: {
    checkSpeechSupport() {
      return !!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia && (window.AudioContext || window.webkitAudioContext))
    },

    async toggleRecording() {
      if (!this.speechSupported || this.isStreaming || this.isSpeechConnecting) return
      if (this.isRecording) {
        this.stopRecording({ keepText: true })
        return
      }
      await this.startRecording()
    },

    async startRecording() {
      this.speechChunks = []
      this.isSpeechConnecting = true
      this.speechStatusText = t('Preparing microphone...')
      try {
        await this.openMicrophone()
        this.isRecording = true
        this.speechStatusText = t('Recording. Select Stop recording to finish.')
      } catch (err) {
        this.cleanupAudio()
        this.speechStatusText = ''
        this.$message.error(t('Failed to start voice input'))
      } finally {
        this.isSpeechConnecting = false
      }
    },

    async openMicrophone() {
      const AudioContextCtor = window.AudioContext || window.webkitAudioContext
      const mediaStream = await navigator.mediaDevices.getUserMedia({ audio: true })
      const audioContext = new AudioContextCtor()
      const source = audioContext.createMediaStreamSource(mediaStream)
      const processor = audioContext.createScriptProcessor(2048, 1, 1)

      processor.onaudioprocess = event => {
        if (!this.isRecording) return
        const channel = event.inputBuffer.getChannelData(0)
        const pcm = this.floatTo16BitPCM(this.downsampleBuffer(channel, audioContext.sampleRate, 16000))
        if (pcm.byteLength > 0) {
          this.speechChunks.push(new Int16Array(pcm.slice(0)))
        }
      }

      source.connect(processor)
      processor.connect(audioContext.destination)

      this.speechMediaStream = mediaStream
      this.speechAudioContext = audioContext
      this.speechSource = source
      this.speechProcessor = processor
    },

    stopRecording({ keepText } = { keepText: true }) {
      const recordedChunks = this.speechChunks.slice()
      this.speechChunks = []
      this.isRecording = false
      this.isSpeechConnecting = false
      this.cleanupAudio()
      if (!keepText) {
        this.inputMessage = ''
      }
      if (recordedChunks.length) {
        this.isSpeechConnecting = true
        this.speechStatusText = t('Recording stopped. Transcribing...')
        const samples = this.mergePcmChunks(recordedChunks)
        const audioData = this.encodeWavBase64(samples, 16000)
        return transcribeSpeech({ audioData, mimeType: 'audio/wav' })
          .then(res => {
            const text = (((res || {}).data || {}).text || '').trim()
            if (text) {
              this.inputMessage = this.inputMessage ? `${this.inputMessage} ${text}` : text
              this.speechStatusText = t('Transcription ready to send')
            } else {
              this.speechStatusText = ''
              this.$message.warning(t('No valid voice content was recognized'))
            }
          })
          .catch(err => {
            this.speechStatusText = ''
            this.$message.error(t('Speech transcription is temporarily unavailable. Please try again later'))
          })
          .finally(() => {
            this.isSpeechConnecting = false
          })
      }
      this.speechStatusText = ''
    },

    cleanupAudio() {
      if (this.speechProcessor) {
        this.speechProcessor.disconnect()
        this.speechProcessor.onaudioprocess = null
        this.speechProcessor = null
      }
      if (this.speechSource) {
        this.speechSource.disconnect()
        this.speechSource = null
      }
      if (this.speechMediaStream) {
        this.speechMediaStream.getTracks().forEach(track => track.stop())
        this.speechMediaStream = null
      }
      if (this.speechAudioContext) {
        this.speechAudioContext.close()
        this.speechAudioContext = null
      }
    },

    downsampleBuffer(buffer, inputRate, targetRate) {
      if (inputRate === targetRate) {
        return buffer
      }
      const sampleRateRatio = inputRate / targetRate
      const newLength = Math.round(buffer.length / sampleRateRatio)
      const result = new Float32Array(newLength)
      let offsetResult = 0
      let offsetBuffer = 0
      while (offsetResult < result.length) {
        const nextOffsetBuffer = Math.round((offsetResult + 1) * sampleRateRatio)
        let accum = 0
        let count = 0
        for (let i = offsetBuffer; i < nextOffsetBuffer && i < buffer.length; i++) {
          accum += buffer[i]
          count++
        }
        result[offsetResult] = count > 0 ? accum / count : 0
        offsetResult++
        offsetBuffer = nextOffsetBuffer
      }
      return result
    },

    floatTo16BitPCM(float32Array) {
      const pcmBuffer = new ArrayBuffer(float32Array.length * 2)
      const view = new DataView(pcmBuffer)
      for (let i = 0; i < float32Array.length; i++) {
        let sample = Math.max(-1, Math.min(1, float32Array[i]))
        sample = sample < 0 ? sample * 0x8000 : sample * 0x7fff
        view.setInt16(i * 2, sample, true)
      }
      return pcmBuffer
    },
    // Load session list
    async loadSessions() {
      try {
        const res = await getSessions()
        this.sessions = res.data || []
      } catch (e) {
        console.error(t('Failed to load session list'), e)
      }
    },

    // New session
    async handleNewSession() {
      try {
        const res = await newSession()
        this.currentSessionId = res.data.sessionId
        this.messages = []
        await this.loadSessions()
      } catch (e) {
        this.$message.error(t('Failed to create new session'))
      }
    },

    // Switch session
    async switchSession(sessionId) {
      this.currentSessionId = sessionId
      try {
        const res = await getConversation(sessionId)
        this.messages = (res.data || []).map(msg => {
          let resources = []
          if (msg.metadataJson) {
            try {
              resources = JSON.parse(msg.metadataJson)
            } catch (e) {}
          }
          return {
            role: msg.role,
            content: msg.content,
            resources: resources
          }
        })
        this.scrollToBottom()
      } catch (e) {
        console.error(t('Failed to load conversation history'), e)
      }
    },

    // Delete session
    async handleDeleteSession(sessionId) {
      try {
        await this.$confirm(t('Delete this conversation?'), t('Tips'), { type: 'warning' })
        await deleteSession(sessionId)
        if (this.currentSessionId === sessionId) {
          this.currentSessionId = ''
          this.messages = []
        }
        await this.loadSessions()
        this.$message.success(t('Deleted successfully'))
      } catch (e) {
        if (e !== 'cancel') {
          this.$message.error(t('Delete failed'))
        }
      }
    },

    // Send quick message
    sendQuick(text) {
      if (this.isStreaming) return
      this.inputMessage = text
      this.handleSend()
    },

    // Send message
    async handleSend(e) {
      if (e) e.preventDefault()
      if (this.isRecording || this.isSpeechConnecting) {
        await this.stopRecording({ keepText: true })
      }
      const message = this.inputMessage.trim()
      if (!message || this.isStreaming) return

      // If there is no session，Create first
      if (!this.currentSessionId) {
        await this.handleNewSession()
      }

      // Add user message
      this.messages.push({ role: 'user', content: message })
      this.inputMessage = ''
      this.scrollToBottom()

      // Start SSE Streaming requests
      this.startSSE(message)
    },

    // Start SSE Streaming requests
    startSSE(message) {
      this.isStreaming = true
      this.streamingText = ''
      this.streamingPhase = 'INTENT_ANALYZING'
      this.streamingAgents = []
      this.streamingResources = []

      const stream = chatStream({
        message: message,
        sessionId: this.currentSessionId
      }, {
        onEvent: this.processSSEEvent,
        onDone: this.finishStreaming,
        onError: err => {
          console.error('SSE Request error', err)
          this.$message.error(t('AI Streaming connection exception'))
          this.finishStreaming()
        }
      })

      this._sseController = stream
    },

    // Processing a single SSE event
    processSSEEvent(eventName, data) {
      switch (eventName) {
        case 'token':
          this.streamingText += data
          this.streamingPhase = 'GENERATING'
          this.scrollToBottom()
          break

        case 'tokenDone':
          break

        case 'phase':
          this.streamingPhase = data
          break

        case 'intent':
          try {
            const intentData = JSON.parse(data)
            this.streamingPhase = 'INTENT_DONE'
            console.log(t('Intent recognition:'), intentData)
          } catch (e) {}
          break

        case 'selectedAgents':
          try {
            const agents = JSON.parse(data)
            this.streamingAgents = agents.map(name => ({
              name: name,
              displayName: this.getAgentDisplayName(name),
              status: 'running'
            }))
            this.streamingPhase = 'AGENTS_RUNNING'
          } catch (e) {}
          break

        case 'agentProgress':
          try {
            const progress = JSON.parse(data)
            const agentName = progress.agentName || progress.name
            if (!agentName) break

            const normalizedStatus = progress.status === 'revised'
              ? 'completed'
              : (progress.status || 'running')
            const agent = this.streamingAgents.find(a => a.name === agentName)

            if (agent) {
              this.$set(agent, 'displayName', progress.displayName || agent.displayName || this.getAgentDisplayName(agentName))
              this.$set(agent, 'status', normalizedStatus)
              if (progress.durationMs !== undefined && progress.durationMs !== null) {
                this.$set(agent, 'durationMs', progress.durationMs)
              }
            } else {
              const newAgent = {
                name: agentName,
                displayName: progress.displayName || this.getAgentDisplayName(agentName),
                status: normalizedStatus
              }
              if (progress.durationMs !== undefined && progress.durationMs !== null) {
                newAgent.durationMs = progress.durationMs
              }
              this.streamingAgents.push(newAgent)
            }
            this.streamingPhase = 'AGENTS_RUNNING'
          } catch (e) {}
          break

        case 'resource':
        case 'revisionResource':
          try {
            const resource = JSON.parse(data)
            if (eventName === 'revisionResource' && resource.revisionOf) {
              const oldIndex = this.streamingResources.findIndex(item =>
                item.persistedId === resource.revisionOf || item.resourceId === resource.revisionOf || item.id === resource.revisionOf
              )
              if (oldIndex >= 0) {
                this.$set(this.streamingResources, oldIndex, resource)
              } else {
                this.streamingResources.push(resource)
              }
            } else {
              this.streamingResources.push(resource)
            }
            const agent = this.streamingAgents.find(a => a.name === resource.agentName)
            if (agent) {
              this.$set(agent, 'status', 'completed')
              if (resource.durationMs !== undefined && resource.durationMs !== null) {
                this.$set(agent, 'durationMs', resource.durationMs)
              }
            }
          } catch (e) {}
          break

        case 'agentMessage':
        case 'review':
        case 'revisionStart':
        case 'revisionDone':
        case 'learningPath':
        case 'resourcePlan':
        case 'finalRecommendations':
          break

        case 'profile':
          this.streamingPhase = 'PROFILE_UPDATED'
          break

        case 'done':
          this.finishStreaming()
          break

        case 'error':
          this.$message.error(t('AI service is temporarily unavailable. Please try again later'))
          this.finishStreaming()
          break
      }
    },

    // Complete streaming output
    finishStreaming() {
      if (this.streamingText || this.streamingResources.length > 0) {
        // mark all agent to complete
        this.streamingAgents.forEach(a => {
          if (a.status === 'running') a.status = 'completed'
        })

        this.messages.push({
          role: 'assistant',
          content: this.streamingText,
          resources: [...this.streamingResources],
          agentProgress: [...this.streamingAgents]
        })
      }
      this.isStreaming = false
      this.streamingText = ''
      this.streamingPhase = ''
      this.streamingAgents = []
      this.streamingResources = []
      this._sseController = null
      this.scrollToBottom()
    },

    // Close SSE
    closeSSE() {
      if (this._sseController) {
        this._sseController.abort()
        this._sseController = null
      }
    },

    // Open resource details
    async openResource(res) {
      const rawId = res.persistedId || res.resourceId || res.id
      if (!rawId) return

      const id = String(rawId).split(':').pop()
      this.resourceDialogTitle = res.displayName || res.title || t('Resource details')
      this.resourceDialogContent = ''
      this.resourceDialogImageSrc = ''
      this.resourceDialogType = res.resourceType || res.type || ''
      this.resourceDialogTag = ''
      this.resourceDialogVisible = true
      this.resourceDialogLoading = true
      this.releaseAnimationFrame()

      try {
        const detail = await getResourceDetail(id)
        const data = detail.data || {}
        this.resourceDialogType = data.type || this.resourceDialogType
        this.resourceDialogContent = data.content || t('No content yet')
        this.resourceDialogImageSrc = data.sourceUrl || data.coverUrl || ''
        this.resourceDialogTag = data.tag || ''

        if (this.resourceDialogType === 'animation') {
          const html = await fetchAnimationHtml(id)
          this.animationFrameUrl = URL.createObjectURL(new Blob([html], { type: 'text/html' }))
        }
      } catch (e) {
        this.resourceDialogContent = t('Loading failed')
        this.resourceDialogImageSrc = ''
        this.$message.error(t('Failed to load resource details'))
      } finally {
        this.resourceDialogLoading = false
      }
    },

    releaseAnimationFrame() {
      if (this.animationFrameUrl) {
        URL.revokeObjectURL(this.animationFrameUrl)
        this.animationFrameUrl = ''
      }
    },

    // Rendering Markdown
    renderMarkdown(text) {
      if (!text) return ''
      try {
        const html = typeof markedParser === 'function' ? markedParser(text) : String(text)
        return sanitizeHtml(html)
      } catch (e) {
        console.error('Markdown Rendering failed:', e)
        return sanitizeHtml(String(text).replace(/\n/g, '<br>'))
      }
    },

    isMindmapImageTag(tag) {
      return typeof tag === 'string' && tag.split(',').includes('png_base64')
    },

    // Scroll to bottom
    scrollToBottom() {
      this.$nextTick(() => {
        const el = this.$refs.messageList
        if (el) {
          el.scrollTop = el.scrollHeight
        }
      })
    },

    // Format duration
    formatDuration(ms) {
      if (ms < 1000) return ms + 'ms'
      return (ms / 1000).toFixed(1) + 's'
    },

    // Get the step icon
    getStepIcon(status) {
      switch (status) {
        case 'running': return 'el-icon-loading'
        case 'completed': return 'el-icon-circle-check'
        case 'failed': return 'el-icon-circle-close'
        default: return 'el-icon-time'
      }
    },

    // Get the agent display name
    getAgentDisplayName(name) {
      const nameMap = {
        textReply: t('Text reply Agent'),
        docGen: t('Document generation Agent'),
        quizGen: t('Quiz generation Agent'),
        mindmapGen: t('Mind map Agent'),
        codeGen: t('Code examples Agent'),
        animationGen: t('Learning animation Agent'),
        videoGen: t('Video generation Agent')
      }
      return nameMap[name] || name
    },

    // Get the resource icon
    getResourceIcon(type) {
      const iconMap = {
        document: '📄',
        quiz: '📝',
        mindmap: '🧠',
        code: '💻',
        animation: '🎬',
        video: '🎥'
      }
      return iconMap[type] || '📦'
    },

    // Get resource type name
    getResourceTypeName(type) {
      const typeMap = {
        document: t('Learning document'),
        quiz: t('Practice question bank'),
        mindmap: t('Mind map'),
        code: t('Code examples'),
        animation: t('Learning animation'),
        video: t('Teaching video')
      }
      return typeMap[type] || type
    },

    // Get resource tag type
    getResourceTagType(type) {
      const typeMap = {
        document: '',
        quiz: 'success',
        mindmap: 'warning',
        code: 'info',
        animation: 'danger',
        video: 'danger'
      }
      return typeMap[type] || ''
    }
  }
}
</script>

<style scoped lang="scss">
.edu-chat {
  display: flex;
  height: calc(100vh - 84px);
  padding: 0;
  background: #f0f2f5;
}

// Session list on the left
.chat-sidebar {
  width: 280px;
  background: #fff;
  border-right: 1px solid #e8e8e8;
  display: flex;
  flex-direction: column;

  .sidebar-header {
    padding: 16px;
    border-bottom: 1px solid #e8e8e8;
  }

  .session-list {
    flex: 1;
    overflow-y: auto;
    padding: 8px;
  }

  .session-item {
    padding: 12px;
    border-radius: 8px;
    cursor: pointer;
    margin-bottom: 4px;
    transition: all 0.2s;

    &:hover {
      background: #f5f7fa;
    }

    &.active {
      background: #e6f7ff;
      border-left: 3px solid #1890ff;
    }

    .session-title {
      font-size: 14px;
      color: #333;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .session-meta {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-top: 4px;
      font-size: 12px;
      color: #999;
    }
  }

  .empty-tip {
    text-align: center;
    color: #999;
    padding: 20px;
  }
}

// Right dialogue area
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
}

// Welcome page
.welcome {
  text-align: center;
  padding: 80px 20px;

  .welcome-icon {
    font-size: 72px;
    margin-bottom: 20px;
  }

  h2 {
    color: #1a1a1a;
    margin-bottom: 12px;
    font-size: 28px;
  }

  p {
    color: #666;
    margin-bottom: 24px;
    font-size: 16px;
  }

  .agent-tags {
    display: flex;
    justify-content: center;
    gap: 12px;
    margin-bottom: 32px;
    flex-wrap: wrap;
  }

  .quick-actions {
    display: flex;
    justify-content: center;
    gap: 12px;
    flex-wrap: wrap;
  }
}

// Message item
.message-item {
  display: flex;
  margin-bottom: 24px;

  &.user {
    flex-direction: row-reverse;

    .message-content {
      background: linear-gradient(135deg, #1890ff, #096dd9);
      color: #fff;
      border-radius: 16px 0 16px 16px;
      max-width: 65%;
    }

    .message-text {
      font-size: 15px;
    }
  }

  &.assistant {
    .message-content {
      max-width: 80%;
    }
  }
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
  background: #f0f2f5;
}

.message-content {
  margin: 0 12px;
}

.message-text {
  line-height: 1.8;
  word-break: break-word;
  font-size: 15px;
}

// Markdown Rendering style
.markdown-body {
  h1, h2, h3, h4, h5, h6 {
    margin-top: 16px;
    margin-bottom: 8px;
    font-weight: 600;
    color: #1a1a1a;
  }

  h1 { font-size: 24px; border-bottom: 1px solid #e8e8e8; padding-bottom: 8px; }
  h2 { font-size: 20px; border-bottom: 1px solid #e8e8e8; padding-bottom: 6px; }
  h3 { font-size: 18px; }
  h4 { font-size: 16px; }

  p {
    margin-bottom: 12px;
  }

  ul, ol {
    padding-left: 24px;
    margin-bottom: 12px;

    li {
      margin-bottom: 4px;
    }
  }

  blockquote {
    border-left: 4px solid #1890ff;
    padding: 8px 16px;
    margin: 12px 0;
    background: #f0f8ff;
    color: #666;
  }

  code {
    background: #f5f5f5;
    padding: 2px 6px;
    border-radius: 4px;
    font-family: 'Monaco', 'Menlo', monospace;
    font-size: 13px;
    color: #e74c3c;
  }

  pre {
    background: #1e1e1e;
    color: #d4d4d4;
    padding: 16px;
    border-radius: 8px;
    overflow-x: auto;
    margin: 12px 0;

    code {
      background: none;
      color: inherit;
      padding: 0;
    }
  }

  table {
    border-collapse: collapse;
    width: 100%;
    margin: 12px 0;

    th, td {
      border: 1px solid #e8e8e8;
      padding: 8px 12px;
      text-align: left;
    }

    th {
      background: #fafafa;
      font-weight: 600;
    }

    tr:hover td {
      background: #f5f7fa;
    }
  }

  a {
    color: #1890ff;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }

  hr {
    border: none;
    border-top: 1px solid #e8e8e8;
    margin: 16px 0;
  }

  img {
    max-width: 100%;
    border-radius: 4px;
  }
}

// Agent workflow
.agent-workflow {
  background: #fafafa;
  border: 1px solid #e8e8e8;
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 16px;

  &.working {
    background: linear-gradient(135deg, #f0f9ff, #e6f7ff);
    border-color: #91d5ff;
  }

  .workflow-header {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;
    font-size: 14px;
    font-weight: 500;
    color: #333;

    i {
      color: #1890ff;
    }
  }

  .workflow-phase {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px;
    background: #fff;
    border-radius: 8px;
    margin-bottom: 12px;

    .phase-icon {
      width: 36px;
      height: 36px;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      background: #1890ff;
      color: #fff;

      &.analyzing {
        animation: pulse 1.5s infinite;
      }
    }

    .phase-text {
      font-size: 14px;
      color: #666;
    }
  }
}

.workflow-steps {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.step-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: #fff;
  border: 1px solid #e8e8e8;
  border-radius: 8px;
  font-size: 13px;
  transition: all 0.3s;

  &.running {
    border-color: #1890ff;
    background: #e6f7ff;

    .step-icon {
      color: #1890ff;
    }
  }

  &.completed {
    border-color: #52c41a;
    background: #f6ffed;

    .step-icon {
      color: #52c41a;
    }
  }

  .step-icon {
    font-size: 16px;
    color: #999;
  }

  .step-info {
    display: flex;
    flex-direction: column;

    .step-name {
      font-weight: 500;
      color: #333;
    }

    .step-status {
      font-size: 12px;
      color: #999;

      &.success {
        color: #52c41a;
      }
    }

    .step-time {
      font-size: 12px;
      color: #999;
    }
  }
}

// Streaming text cursor
.streaming-text {
  position: relative;

  .cursor {
    display: inline-block;
    animation: blink 1s infinite;
    color: #1890ff;
    font-weight: bold;
  }
}

// Resource area
.resource-section {
  margin-top: 16px;

  .resource-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 14px;
    font-weight: 500;
    color: #333;
    margin-bottom: 12px;

    i {
      color: #1890ff;
    }
  }
}

.resource-cards {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.resource-card {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: #fff;
  border: 1px solid #e8e8e8;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s;
  min-width: 200px;

  &:hover {
    border-color: #1890ff;
    box-shadow: 0 4px 12px rgba(24, 144, 255, 0.15);
    transform: translateY(-2px);
  }

  &.new {
    animation: slideIn 0.3s ease-out;
    border-color: #52c41a;
    background: #f6ffed;
  }

  .card-icon {
    font-size: 32px;
    margin-right: 12px;
  }

  .card-info {
    flex: 1;

    .card-name {
      font-size: 14px;
      font-weight: 500;
      color: #333;
      margin-bottom: 4px;
    }

    .card-meta {
      display: flex;
      align-items: center;
      gap: 8px;

      .quality {
        font-size: 12px;
        color: #52c41a;

        i {
          margin-right: 2px;
        }
      }
    }
  }

  .card-action {
    color: #999;
  }
}

// Input area
.input-area {
  padding: 20px 24px;
  border-top: 1px solid #e8e8e8;
  background: #fff;

  .input-wrapper {
    display: flex;
    gap: 12px;
    align-items: flex-end;
  }

  .mic-btn,
  .send-btn {
    height: 56px;
    padding: 0 24px;
    font-size: 16px;
  }

  .mic-btn {
    min-width: 132px;
    transition: all 0.2s ease;

    &.recording {
      background: #ff4d4f;
      border-color: #ff4d4f;
      color: #fff;
      box-shadow: 0 10px 24px rgba(255, 77, 79, 0.24);
      animation: micPulse 1.4s ease-in-out infinite;
    }

    &.processing {
      color: #1677ff;
      border-color: #b6d4fe;
      background: #f3f8ff;
    }
  }

  .speech-status {
    margin-top: 10px;
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 8px 12px;
    border-radius: 999px;
    font-size: 13px;
    color: #666;
    background: #f5f7fa;

    .status-dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: currentColor;
      flex: 0 0 auto;
    }

    &.recording {
      color: #d9363e;
      background: #fff1f0;

      .status-dot {
        animation: dotPulse 1.1s ease-in-out infinite;
      }
    }

    &.processing {
      color: #1677ff;
      background: #f3f8ff;
    }
  }
}

@keyframes micPulse {
  0%,
  100% {
    transform: scale(1);
    box-shadow: 0 10px 24px rgba(255, 77, 79, 0.24);
  }

  50% {
    transform: scale(1.03);
    box-shadow: 0 14px 30px rgba(255, 77, 79, 0.34);
  }
}

@keyframes dotPulse {
  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }

  50% {
    opacity: 0.45;
    transform: scale(1.18);
  }
}

// Resource details pop-up window
.resource-detail {
  max-height: 60vh;
  overflow-y: auto;

  .detail-image {
    text-align: center;
    padding: 20px;

    img {
      max-width: 100%;
      border-radius: 8px;
      box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
    }
  }

  .detail-code {
    pre {
      background: #1e1e1e;
      color: #d4d4d4;
      padding: 20px;
      border-radius: 8px;
      overflow-x: auto;

      code {
        font-family: 'Monaco', 'Menlo', monospace;
        font-size: 14px;
        line-height: 1.6;
      }
    }
  }

  .detail-animation {
    height: 62vh;

    iframe {
      width: 100%;
      height: 100%;
      border: 1px solid #e8e8e8;
      border-radius: 8px;
      background: #fff;
    }
  }

  .detail-content {
    line-height: 1.8;
    font-size: 15px;
  }
}

// Animation
@keyframes pulse {
  0% { opacity: 1; }
  50% { opacity: 0.5; }
  100% { opacity: 1; }
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>
