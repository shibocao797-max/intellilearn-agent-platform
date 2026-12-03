<template>
  <el-dialog :title="type === 'log' ? $t('Scheduling log details') : $t('Mission details')" :visible.sync="visible" width="780px" append-to-body @close="$emit('update:visible', false)">
    <div class="detail-wrap">

      <template v-if="type === 'log'">
        <!-- Basic information -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-info"></i> {{ $t('Basic information') }}</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Log number') }}</span><span class="detail-value">{{ form.jobLogId }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">{{ $t('Execution status') }}</span>
                <el-tag v-if="form.status == 0" type="success" size="small">{{ $t('Active') }}</el-tag>
                <el-tag v-else type="danger" size="small">{{ $t('failed') }}</el-tag>
              </div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Start time') }}</span><span class="detail-value">{{ form.startTime }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('end time') }}</span><span class="detail-value">{{ form.endTime }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Recording time') }}</span><span class="detail-value">{{ form.createTime }}</span></div>
            </el-col>
            <el-col :span="12" v-if="form.status == 0 && form.startTime && form.endTime">
              <div class="detail-item"><span class="detail-label">{{ $t('Execution time') }}</span><span class="detail-value">{{ costTime }} {{ $t('milliseconds') }}</span></div>
            </el-col>
          </el-row>
        </div>

        <!-- Mission information -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-time"></i> {{ $t('Mission information') }}</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Task name') }}</span><span class="detail-value">{{ form.jobName }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">{{ $t('Task grouping') }}</span>
                <dict-tag :options="dict.type.sys_job_group" :value="form.jobGroup" />
              </div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="24">
              <div class="detail-item"><span class="detail-label">{{ $t('Log information') }}</span><span class="detail-value">{{ form.jobMessage }}</span></div>
            </el-col>
          </el-row>
        </div>

        <!-- call target -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-s-operation"></i> {{ $t('call target') }}</div>
          <div class="code-body">
            <div class="code-wrap"><pre class="code-pre">{{ form.invokeTarget || $t('（None）') }}</pre></div>
          </div>
        </div>

        <!-- Exception information -->
        <div class="detail-card" v-if="form.status == 1">
          <div class="detail-card-title error-title"><i class="el-icon-warning"></i> {{ $t('Exception information') }}</div>
          <div class="error-body"><div class="error-msg">{{ form.exceptionInfo }}</div></div>
        </div>

      </template>

      <template v-else>
        <!-- Task configuration -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-setting"></i> {{ $t('Task configuration') }}</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Task number') }}</span><span class="detail-value">{{ form.jobId }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Task name') }}</span><span class="detail-value">{{ form.jobName }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">{{ $t('Task grouping') }}</span>
                <dict-tag :options="dict.type.sys_job_group" :value="form.jobGroup" />
              </div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">{{ $t('Execution status') }}</span>
                <el-tag v-if="form.status == 0" type="success" size="small">{{ $t('Active') }}</el-tag>
                <el-tag v-else type="info" size="small">{{ $t('Pause') }}</el-tag>
              </div>
            </el-col>
          </el-row>
        </div>

        <!-- Scheduling information -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-date"></i> {{ $t('Scheduling information') }}</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('cron Expression') }}</span><span class="detail-value mono">{{ form.cronExpression }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Next execution time') }}</span><span class="detail-value">{{ parseTime(form.nextValidTime) }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">{{ $t('Execution strategy') }}</span>
                <el-tag v-if="form.misfirePolicy == 0" type="info" size="small">{{ $t('Default policy') }}</el-tag>
                <el-tag v-else-if="form.misfirePolicy == 1" type="warning" size="small">{{ $t('Execute immediately') }}</el-tag>
                <el-tag v-else-if="form.misfirePolicy == 2" type="primary" size="small">{{ $t('Execute once') }}</el-tag>
                <el-tag v-else-if="form.misfirePolicy == 3" type="danger" size="small">{{ $t('Abort execution') }}</el-tag>
              </div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">{{ $t('Concurrent execution') }}</span>
                <el-tag v-if="form.concurrent == 0" type="success" size="small">{{ $t('Allowed') }}</el-tag>
                <el-tag v-else type="danger" size="small">{{ $t('Prohibited') }}</el-tag>
              </div>
            </el-col>
          </el-row>
        </div>

        <!-- Execution method -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-s-operation"></i> {{ $t('Execution method') }}</div>
          <div class="code-body">
            <div class="code-wrap"><pre class="code-pre">{{ form.invokeTarget || $t('（None）') }}</pre></div>
          </div>
        </div>

        <!-- Meta information -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-document"></i> {{ $t('Meta information') }}</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Creator') }}</span><span class="detail-value">{{ form.createBy || '-' }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Created at') }}</span><span class="detail-value">{{ form.createTime }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Updated by') }}</span><span class="detail-value">{{ form.updateBy || '-' }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">{{ $t('Update time') }}</span><span class="detail-value">{{ form.updateTime || '-' }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row" v-if="form.remark">
            <el-col :span="24">
              <div class="detail-item"><span class="detail-label">{{ $t('Notes') }}</span><span class="detail-value">{{ form.remark }}</span></div>
            </el-col>
          </el-row>
        </div>
      </template>
    </div>
  </el-dialog>
</template>

<script>
export default {
  dicts: ['sys_job_group'],
  props: {
    visible: { type: Boolean, default: false },
    row: { type: Object, default: () => ({}) },
    // 'job' Mission details | 'log' Scheduling log details
    type: { type: String, default: 'job' }
  },
  computed: {
    form() { return this.row || {} },
    costTime() {
      if (!this.form.startTime || !this.form.endTime) return 0
      return new Date(this.form.endTime).getTime() - new Date(this.form.startTime).getTime()
    }
  }
}
</script>

<style scoped>
.detail-label {
  width: 80px;
}
</style>
