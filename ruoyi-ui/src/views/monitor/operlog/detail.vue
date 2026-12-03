<template>
  <el-dialog :title="$t('Operation log details')" :visible.sync="visible" width="780px" append-to-body @close="$emit('update:visible', false)">
    <div class="detail-wrap">
      <!-- Basic information -->
      <div class="detail-card">
        <div class="detail-card-title"><i class="el-icon-info"></i> {{ $t('Basic information') }}</div>
        <el-row class="detail-row">
          <el-col :span="12">
            <div class="detail-item"><span class="detail-label">{{ $t('Operation module') }}</span><span class="detail-value">{{ form.title }}</span></div>
          </el-col>
          <el-col :span="12">
            <div class="detail-item"><span class="detail-label">{{ $t('Business type') }}</span><span class="detail-value">{{ typeLabel }}</span></div>
          </el-col>
        </el-row>
        <el-row class="detail-row">
          <el-col :span="12">
            <div class="detail-item"><span class="detail-label">{{ $t('Operation time') }}</span><span class="detail-value">{{ form.operTime }}</span></div>
          </el-col>
          <el-col :span="12">
            <div class="detail-item">
              <span class="detail-label">{{ $t('Execution status') }}</span>
              <el-tag v-if="form.status === 0" type="success" size="small"><i class="el-icon-check"></i> {{ $t('Active') }}</el-tag>
              <el-tag v-else type="danger" size="small"><i class="el-icon-close"></i> {{ $t('Exception') }}</el-tag>
            </div>
          </el-col>
        </el-row>
      </div>

      <!-- Operator -->
      <div class="detail-card">
        <div class="detail-card-title"><i class="el-icon-user"></i> {{ $t('Operator') }}</div>
        <el-row class="detail-row">
          <el-col :span="12">
            <div class="detail-item"><span class="detail-label">{{ $t('Operator') }}</span><span class="detail-value">{{ form.operName }}</span></div>
          </el-col>
          <el-col :span="12" v-if="form.deptName">
            <div class="detail-item"><span class="detail-label">{{ $t('Department') }}</span><span class="detail-value">{{ form.deptName }}</span></div>
          </el-col>
        </el-row>
        <el-row class="detail-row">
          <el-col :span="24">
            <div class="detail-item">
              <span class="detail-label">{{ $t('Operation address') }}</span>
              <span class="detail-value">{{ form.operIp }}&nbsp;&nbsp;<span class="detail-location">{{ form.operLocation }}</span></span>
            </div>
          </el-col>
        </el-row>
      </div>

      <!-- Request information -->
      <div class="detail-card">
        <div class="detail-card-title"><i class="el-icon-sort"></i> {{ $t('Request information') }}</div>
        <el-row class="detail-row">
          <el-col :span="24">
            <div class="detail-item">
              <span class="detail-label">{{ $t('Request address') }}</span>
              <span class="detail-value">
                <span :class="'method-tag method-' + form.requestMethod">{{ form.requestMethod }}</span>
                {{ form.operUrl }}
              </span>
            </div>
          </el-col>
        </el-row>
        <el-row class="detail-row">
          <el-col :span="24">
            <div class="detail-item"><span class="detail-label">{{ $t('Operation method') }}</span><span class="detail-value mono">{{ form.method }}</span></div>
          </el-col>
        </el-row>
        <el-row class="detail-row">
          <el-col :span="12">
            <div class="detail-item"><span class="detail-label">{{ $t('Time consuming') }}</span><span class="detail-value">{{ form.costTime }} {{ $t('milliseconds') }}</span></div>
          </el-col>
        </el-row>
      </div>

      <!-- Request parameters -->
      <div class="detail-card">
        <div class="detail-card-title"><i class="el-icon-upload2"></i> {{ $t('Request parameters') }}</div>
        <div class="code-body">
          <div class="code-wrap">
            <div class="code-action">
              <el-button size="mini" icon="el-icon-copy-document" @click="copyText(form.operParam)">{{ $t('Copy') }}</el-button>
            </div>
            <pre class="code-pre">{{ formatJson(form.operParam) }}</pre>
          </div>
        </div>
      </div>

      <!-- Return parameters -->
      <div class="detail-card">
        <div class="detail-card-title"><i class="el-icon-download"></i> {{ $t('Return parameters') }}</div>
        <div class="code-body">
          <div class="code-wrap">
            <div class="code-action">
              <el-button size="mini" icon="el-icon-copy-document" @click="copyText(form.jsonResult)">{{ $t('Copy') }}</el-button>
            </div>
            <pre class="code-pre">{{ formatJson(form.jsonResult) }}</pre>
          </div>
        </div>
      </div>

      <!-- Exception information -->
      <div class="detail-card" v-if="form.status !== 0">
        <div class="detail-card-title error-title"><i class="el-icon-warning"></i> {{ $t('Exception information') }}</div>
        <div class="error-body">
          <div class="error-msg">{{ form.errorMsg }}</div>
        </div>
      </div>

    </div>
  </el-dialog>
</template>

<script>
import { t } from '@/locales'

export default {
  name: 'OperlogDetail',
  dicts: ['sys_oper_type'],
  props: {
    visible: { type: Boolean, default: false },
    row: { type: Object, default: () => ({}) }
  },
  computed: {
    form() { return this.row || {} },
    typeLabel() { return this.selectDictLabel(this.dict.type.sys_oper_type, this.form.businessType) || '-' }
  },
  methods: {
    formatJson(str) {
      if (!str) return t('（No data）')
      try { return JSON.stringify(JSON.parse(str), null, 2) } catch { return str }
    },
    copyText(str) {
      const text = this.formatJson(str)
      if (navigator.clipboard) {
        navigator.clipboard.writeText(text).then(() => this.$message({ message: t('Copied'), type: 'success', duration: 1500 }))
      } else {
        const ta = document.createElement('textarea')
        ta.value = text
        document.body.appendChild(ta)
        ta.select()
        document.execCommand('copy')
        document.body.removeChild(ta)
        this.$message({ message: t('Copied'), type: 'success', duration: 1500 })
      }
    }
  }
}
</script>
