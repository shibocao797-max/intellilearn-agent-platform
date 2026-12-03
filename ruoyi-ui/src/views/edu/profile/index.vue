<template>
  <div class="app-container">
    <el-card v-loading="loading">
      <div slot="header">
        <span>{{ $t('My study portrait') }}</span>
        <el-tag v-if="profile.version > 0" style="margin-left: 12px;" type="success">
          {{ $t('updated') }} {{ profile.dimensionCount }} {{ $t('dimensions') }}
        </el-tag>
      </div>

      <div v-if="profile.version === 0" class="empty-state">
        <i class="el-icon-user" style="font-size: 48px; color: #ccc;"></i>
        <p>{{ $t('No learning portrait data yet') }}</p>
        <p class="tip">{{ $t('Your learning profile will develop as you study with the AI assistant.') }}</p>
      </div>

      <div v-else class="profile-content">
        <!-- Basic information -->
        <el-row :gutter="20" class="profile-header">
          <el-col :span="8">
            <div class="stat-card">
              <div class="stat-value">{{ profile.dimensionCount || 0 }}</div>
              <div class="stat-label">{{ $t('Portrait dimension') }}</div>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="stat-card">
              <div class="stat-value">{{ profile.version || 0 }}</div>
              <div class="stat-label">{{ $t('Update times') }}</div>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="stat-card">
              <div class="stat-value">{{ profile.lastUpdated ? formatDate(profile.lastUpdated) : '-' }}</div>
              <div class="stat-label">{{ $t('Last updated') }}</div>
            </div>
          </el-col>
        </el-row>

        <!-- Profile dimensions -->
        <div class="dimensions-section">
          <h3>{{ $t('Portrait dimension details') }}</h3>
          <el-row :gutter="16">
            <el-col v-for="(dim, key) in dimensions" :key="key" :span="12">
              <div class="dimension-card">
                <div class="dim-header">
                  <span class="dim-name">{{ getDimensionName(key) }}</span>
                  <el-tag size="mini" :type="getConfidenceType(dim.confidence)">
                    {{ $t('Confidence:') }} {{ (dim.confidence * 100).toFixed(0) }}%
                  </el-tag>
                </div>
                <div class="dim-value">{{ formatDimensionValue(dim.value) }}</div>
                <div v-if="dim.evidence" class="dim-evidence">
                  <span class="label">{{ $t('Evidence:') }} </span>{{ dim.evidence }}
                </div>
              </div>
            </el-col>
          </el-row>
          <div v-if="Object.keys(dimensions).length === 0" class="empty-dim">
            {{ $t('No dimension data yet') }}
          </div>
        </div>

        <!-- Original JSON（Foldable） -->
        <div class="raw-json">
          <el-collapse>
            <el-collapse-item :title="$t('View original portrait JSON')">
              <pre>{{ formatJson(profile.profileJson) }}</pre>
            </el-collapse-item>
          </el-collapse>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script>
import { t } from '@/locales'

import { getProfileDetail } from '@/api/edu/profile'

export default {
  name: 'EduProfile',
  data() {
    return {
      loading: false,
      profile: {
        version: 0,
        dimensionCount: 0,
        lastUpdated: '',
        profileJson: ''
      },
      dimensions: {}
    }
  },
  created() {
    this.loadProfile()
  },
  methods: {
    async loadProfile() {
      this.loading = true
      try {
        const res = await getProfileDetail()
        this.profile = res.data || this.profile
        this.dimensions = res.data.dimensions || {}
      } catch (e) {
        console.error(t('Failed to load image'), e)
      } finally {
        this.loading = false
      }
    },

    getDimensionName(key) {
      const nameMap = {
        knowledgeLevel: t('Knowledge level'),
        cognitiveStyle: t('Cognitive style'),
        learningPace: t('Learning rhythm'),
        weakPoints: t('Weak knowledge points'),
        interests: t('Interest direction'),
        learningGoal: t('Learning objectives'),
        preferredResourceType: t('Preferred resource type'),
        major: 'Professional',
        grade: 'Grade'
      }
      return nameMap[key] || key
    },

    getConfidenceType(confidence) {
      if (confidence >= 0.8) return 'success'
      if (confidence >= 0.6) return 'warning'
      return 'danger'
    },

    formatDimensionValue(value) {
      if (Array.isArray(value)) return value.join(', ')
      if (typeof value === 'object') return JSON.stringify(value)
      return String(value)
    },

    formatDate(dateStr) {
      if (!dateStr) return '-'
      return dateStr.substring(0, 10)
    },

    formatJson(jsonStr) {
      try {
        return JSON.stringify(JSON.parse(jsonStr), null, 2)
      } catch (e) {
        return jsonStr || '{}'
      }
    }
  }
}
</script>

<style scoped lang="scss">
.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #999;

  p {
    margin-top: 16px;
    font-size: 16px;
  }

  .tip {
    font-size: 14px;
    color: #bbb;
  }
}

.profile-header {
  margin-bottom: 30px;
}

.stat-card {
  text-align: center;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;

  .stat-value {
    font-size: 28px;
    font-weight: 600;
    color: #1890ff;
  }

  .stat-label {
    margin-top: 8px;
    font-size: 14px;
    color: #666;
  }
}

.dimensions-section {
  h3 {
    font-size: 16px;
    margin-bottom: 16px;
    color: #333;
  }
}

.dimension-card {
  padding: 16px;
  background: #fff;
  border: 1px solid #e8e8e8;
  border-radius: 8px;
  margin-bottom: 16px;

  .dim-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;

    .dim-name {
      font-weight: 600;
      color: #333;
    }
  }

  .dim-value {
    font-size: 15px;
    color: #1890ff;
    margin-bottom: 8px;
  }

  .dim-evidence {
    font-size: 13px;
    color: #999;

    .label {
      color: #666;
    }
  }
}

.empty-dim {
  text-align: center;
  color: #999;
  padding: 40px;
}

.raw-json {
  margin-top: 24px;

  pre {
    background: #f5f7fa;
    padding: 16px;
    border-radius: 8px;
    overflow-x: auto;
    font-size: 13px;
    line-height: 1.5;
  }
}
</style>
