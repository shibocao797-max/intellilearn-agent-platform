<template>
  <el-dialog :title="type === 'log' ? 'Scheduling log details' : 'Mission details'" :visible.sync="visible" width="780px" append-to-body @close="$emit('update:visible', false)">
    <div class="detail-wrap">

      <template v-if="type === 'log'">
        <!-- Basic information -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-info"></i> Basic information</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Log number</span><span class="detail-value">{{ form.jobLogId }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">Execution status</span>
                <el-tag v-if="form.status == 0" type="success" size="small">Active</el-tag>
                <el-tag v-else type="danger" size="small">failed</el-tag>
              </div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Start time</span><span class="detail-value">{{ form.startTime }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">end time</span><span class="detail-value">{{ form.endTime }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Recording time</span><span class="detail-value">{{ form.createTime }}</span></div>
            </el-col>
            <el-col :span="12" v-if="form.status == 0 && form.startTime && form.endTime">
              <div class="detail-item"><span class="detail-label">Execution time</span><span class="detail-value">{{ costTime }} milliseconds</span></div>
            </el-col>
          </el-row>
        </div>

        <!-- Mission information -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-time"></i> Mission information</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Task name</span><span class="detail-value">{{ form.jobName }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">Task grouping</span>
                <dict-tag :options="dict.type.sys_job_group" :value="form.jobGroup" />
              </div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="24">
              <div class="detail-item"><span class="detail-label">Log information</span><span class="detail-value">{{ form.jobMessage }}</span></div>
            </el-col>
          </el-row>
        </div>

        <!-- call target -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-s-operation"></i> call target</div>
          <div class="code-body">
            <div class="code-wrap"><pre class="code-pre">{{ form.invokeTarget || '（None）' }}</pre></div>
          </div>
        </div>

        <!-- Exception information -->
        <div class="detail-card" v-if="form.status == 1">
          <div class="detail-card-title error-title"><i class="el-icon-warning"></i> Exception information</div>
          <div class="error-body"><div class="error-msg">{{ form.exceptionInfo }}</div></div>
        </div>

      </template>

      <template v-else>
        <!-- Task configuration -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-setting"></i> Task configuration</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Task number</span><span class="detail-value">{{ form.jobId }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Task name</span><span class="detail-value">{{ form.jobName }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">Task grouping</span>
                <dict-tag :options="dict.type.sys_job_group" :value="form.jobGroup" />
              </div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">Execution status</span>
                <el-tag v-if="form.status == 0" type="success" size="small">Active</el-tag>
                <el-tag v-else type="info" size="small">Pause</el-tag>
              </div>
            </el-col>
          </el-row>
        </div>

        <!-- Scheduling information -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-date"></i> Scheduling information</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">cron Expression</span><span class="detail-value mono">{{ form.cronExpression }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Next execution time</span><span class="detail-value">{{ parseTime(form.nextValidTime) }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">Execution strategy</span>
                <el-tag v-if="form.misfirePolicy == 0" type="info" size="small">Default policy</el-tag>
                <el-tag v-else-if="form.misfirePolicy == 1" type="warning" size="small">Execute immediately</el-tag>
                <el-tag v-else-if="form.misfirePolicy == 2" type="primary" size="small">Execute once</el-tag>
                <el-tag v-else-if="form.misfirePolicy == 3" type="danger" size="small">Abort execution</el-tag>
              </div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item">
                <span class="detail-label">Concurrent execution</span>
                <el-tag v-if="form.concurrent == 0" type="success" size="small">Allowed</el-tag>
                <el-tag v-else type="danger" size="small">Prohibited</el-tag>
              </div>
            </el-col>
          </el-row>
        </div>

        <!-- Execution method -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-s-operation"></i> Execution method</div>
          <div class="code-body">
            <div class="code-wrap"><pre class="code-pre">{{ form.invokeTarget || '（None）' }}</pre></div>
          </div>
        </div>

        <!-- Meta information -->
        <div class="detail-card">
          <div class="detail-card-title"><i class="el-icon-document"></i> Meta information</div>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Creator</span><span class="detail-value">{{ form.createBy || '-' }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Created at</span><span class="detail-value">{{ form.createTime }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row">
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Updated by</span><span class="detail-value">{{ form.updateBy || '-' }}</span></div>
            </el-col>
            <el-col :span="12">
              <div class="detail-item"><span class="detail-label">Update time</span><span class="detail-value">{{ form.updateTime || '-' }}</span></div>
            </el-col>
          </el-row>
          <el-row class="detail-row" v-if="form.remark">
            <el-col :span="24">
              <div class="detail-item"><span class="detail-label">Notes</span><span class="detail-value">{{ form.remark }}</span></div>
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
