export function dataOf(result, fallback = null) {
  if (!result || typeof result !== 'object') return fallback
  return result.data ?? fallback
}

export function rowsOf(result) {
  return Array.isArray(result?.rows) ? result.rows : Array.isArray(result?.data) ? result.data : []
}

export function safeJson(value, fallback = null) {
  if (!value) return fallback
  if (typeof value === 'object') return value
  try {
    return JSON.parse(value)
  } catch {
    return fallback
  }
}

export function formatDate(value) {
  if (!value) return 'None yet'

  const text = String(value).trim()
  if (!text) return 'None yet'

  const parsed = new Date(text)
  if (Number.isNaN(parsed.getTime())) {
    return text.replace('T', ' ').slice(0, 19) || text
  }

  const year = parsed.getFullYear()
  const month = String(parsed.getMonth() + 1).padStart(2, '0')
  const day = String(parsed.getDate()).padStart(2, '0')
  const hours = String(parsed.getHours()).padStart(2, '0')
  const minutes = String(parsed.getMinutes()).padStart(2, '0')
  const seconds = String(parsed.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

export function percent(value, fallback = 0) {
  if (value === undefined || value === null || value === '') return fallback
  if (typeof value === 'string' && value.includes('%')) return Number.parseFloat(value) || fallback
  const number = Number(value)
  if (Number.isNaN(number)) return fallback
  return Math.max(0, Math.min(100, number))
}

export function resourceTypeLabel(type) {
  const map = {
    document: 'Learning document',
    article: 'Article',
    quiz: 'Question bank',
    mindmap: 'Mind map',
    code: 'Code examples',
    image: 'Pictures',
    video: 'Video',
    animation: 'Learning animation'
  }
  return map[type] || type || 'Resources'
}

export function resourceIcon(type) {
  const map = {
    document: 'description',
    article: 'article',
    quiz: 'quiz',
    mindmap: 'account_tree',
    code: 'code_blocks',
    image: 'image',
    video: 'smart_display',
    animation: 'animation'
  }
  return map[type] || 'library_books'
}

export function agentLabel(name) {
  const map = {
    textReply: 'Text assistance',
    docGen: 'Document generation',
    quizGen: 'Quiz generation',
    mindmapGen: 'Mind map',
    codeGen: 'Code examples',
    imageGen: 'Image generation',
    videoGen: 'Video generation',
    animationGen: 'Learning animation',
    readingExpand: 'Further reading',
    profileUpdate: 'Profile update',
    qualityReview: 'Quality review',
    learningPath: 'Learning path',
    resourcePlanner: 'Resource planning'
  }
  return sanitizeDisplayText(map[name] || name || 'Agent')
}

function structuredText(value) {
  if (value === undefined || value === null) return ''
  if (Array.isArray(value)) return value.map(structuredText).filter(Boolean).join(', ')
  if (typeof value === 'object') return ''
  return String(value).trim()
}

function structuredMap(value) {
  return value && typeof value === 'object' && !Array.isArray(value) ? value : null
}

function addStructuredField(lines, label, value) {
  const text = structuredText(value)
  if (text) lines.push(`${label}: ${text}`)
}

/** Turns persisted learning-plan JSON into readable text for existing resources. */
export function formatStructuredResourceText(value) {
  const parsed = typeof value === 'string' ? safeJson(value, null) : value
  const data = structuredMap(parsed)
  if (!data) return ''

  const knownKeys = [
    'topic', 'goal', 'recommendStrategy', 'nextBestAction', 'totalEstimatedTime',
    'profileBasis', 'planningRationale', 'stages', 'orderedResources',
    'masteryRubric', 'packageSummary', 'reviewDependency'
  ]
  if (!knownKeys.some(key => data[key] !== undefined && data[key] !== null)) return ''

  const lines = []
  addStructuredField(lines, 'Topic', data.topic)
  addStructuredField(lines, 'Learning objectives', data.goal)
  addStructuredField(lines, 'Recommended strategy', data.recommendStrategy)
  addStructuredField(lines, 'Profile evidence', data.profileBasis)
  addStructuredField(lines, 'Estimated duration', data.totalEstimatedTime)
  addStructuredField(lines, 'Path description', data.planningRationale)

  const packageSummary = structuredMap(data.packageSummary)
  if (packageSummary) {
    const count = structuredText(packageSummary.resourceCount)
    const types = structuredText(packageSummary.resourceTypes)
    if (count || types) {
      lines.push(`Resource pack: ${count ?`${count} items` : ''}${types ?`, contains ${types}` : ''}`)
    }
  }

  const orderedResources = Array.isArray(data.orderedResources) ? data.orderedResources : []
  if (orderedResources.length) {
    lines.push('Recommended order: ')
    orderedResources.forEach((item, index) => {
      const row = structuredMap(item) || {}
      const name = structuredText(row.displayName || row.resourceType) || `Learning resources ${index + 1}`
      const reason = structuredText(row.reason)
      lines.push(`${row.rank || index + 1}. ${name}${reason ?`: ${reason}` : ''}`)
      const useWhen = structuredText(row.useWhen)
      if (useWhen) lines.push(`Timing of use: ${useWhen}`)
    })
  }

  const stages = Array.isArray(data.stages) ? data.stages : []
  if (stages.length) {
    lines.push('Learning stage: ')
    stages.forEach((item, index) => {
      const row = structuredMap(item) || {}
      const name = structuredText(row.stageName) || `Stage ${index + 1}`
      lines.push(`${row.order || index + 1}. ${name}`)
      addStructuredField(lines, 'Target', row.objective)
      addStructuredField(lines, 'Exercise', row.practice)
      addStructuredField(lines, 'Master the standards', row.masteryCriteria)
      addStructuredField(lines, 'Reasons for recommendation', row.recommendReason)
    })
  }

  if (Array.isArray(data.masteryRubric) && data.masteryRubric.length) {
    lines.push(`Master the standards: ${data.masteryRubric.map(structuredText).filter(Boolean).join('; ')}`)
  }
  const reviewDependency = structuredMap(data.reviewDependency)
  if (reviewDependency) {
    const reviewed = structuredText(reviewDependency.reviewedCount)
    const passed = structuredText(reviewDependency.passedCount)
    if (reviewed || passed) lines.push(`Quality Check: checked ${reviewed || 0} items, Passed ${passed || 0} items`)
  }
  addStructuredField(lines, 'Next step', data.nextBestAction)

  return sanitizeDisplayText(lines.filter(Boolean).join('\n'))
}

// Provider/model identifiers are implementation details and should never leak
// into student-facing copy, resource summaries, or error messages.
const PROVIDER_NAME_PATTERN = /\bAgnes(?:[-_\s]*2(?:\.0)?[-_\s]*Flash)?\b/gi

export function sanitizeDisplayText(value) {
  if (value === undefined || value === null) return ''
  return String(value).replace(PROVIDER_NAME_PATTERN, 'Learning assistant')
}

const EMOJI_REGEX = /[\p{Extended_Pictographic}\uFE0F]/gu

function cleanAiLine(line) {
  let text = String(line || '').trimEnd()
  if (!text) return ''

  if (/^\s*([-*_])\1{2,}\s*$/.test(text)) return ''

  text = text.replace(/^\s{0,3}>+\s?/g, '')
  text = text.replace(/^\s{0,3}#{1,6}\s*/g, '')
  text = text.replace(/^\s*[-+*]\s+/g, '· ')
  text = text.replace(/`([^`\n]+)`/g, '$1')
  text = text.replace(/(^|[\s([{（【])\*{1,2}([^*\n]+?)\*{1,2}(?=([\s)\]}）】,，。！？；：:]|$))/g, '$1$2')
  text = text.replace(/(^|[\s([{（【])_{1,2}([^_\n]+?)_{1,2}(?=([\s)\]}）】,，。！？；：:]|$))/g, '$1$2')
  text = text.replace(EMOJI_REGEX, '')
  return text.trim()
}

export function cleanAiDisplayText(value, options = {}) {
  const {
    singleLine = false,
    maxLength = 0,
    keepCodeBlocks = true
  } = options

  if (value === undefined || value === null) return ''

  const rawText = String(value)
  const trimmedRaw = rawText.trim()
  if ((trimmedRaw.startsWith('{') || trimmedRaw.startsWith('['))) {
    const parsed = safeJson(trimmedRaw, null)
    if (parsed) {
      const readable = formatStructuredResourceText(parsed)
      return readable ? cleanAiDisplayText(readable, options) : ''
    }
  }

  let text = rawText
    .replace(/\r\n?/g, '\n')
    .replace(EMOJI_REGEX, '')

  const codeBlocks = []
  text = text.replace(/```[\w-]*\n?([\s\S]*?)```/g, (_, code) => {
    const token = `__CODE_BLOCK_${codeBlocks.length}__`
    codeBlocks.push(String(code || '').trimEnd())
    return `\n${token}\n`
  })

  text = text
    .split('\n')
    .map(cleanAiLine)
    .join('\n')
    .replace(/\n{3,}/g, '\n\n')
    .trim()

  text = text.replace(/__CODE_BLOCK_(\d+)__/g, (_, index) => {
    if (!keepCodeBlocks) return ''
    return codeBlocks[Number(index)] || ''
  })

  if (singleLine) {
    text = text.replace(/\s*\n+\s*/g, ' ').replace(/\s{2,}/g, ' ').trim()
  }

  if (maxLength > 0 && text.length > maxLength) {
    text = `${text.slice(0, maxLength).trimEnd()}…`
  }

  return sanitizeDisplayText(text)
}
