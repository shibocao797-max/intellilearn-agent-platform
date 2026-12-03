<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item :label="$t('Job name')" prop="jobName">
        <el-input
          v-model="queryParams.jobName"
          :placeholder="$t('Please enter the task name')"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Job group')" prop="jobGroup">
        <el-select v-model="queryParams.jobGroup" :placeholder="$t('Please select a task group name')" clearable>
          <el-option
            v-for="dict in dict.type.sys_job_group"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="$t('Job status')" prop="status">
        <el-select v-model="queryParams.status" :placeholder="$t('Please select task status')" clearable>
          <el-option
            v-for="dict in dict.type.sys_job_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('Search') }}</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">{{ $t('Reset') }}</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['monitor:job:add']"
        >{{ $t('Add') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['monitor:job:edit']"
        >{{ $t('Edit') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['monitor:job:remove']"
        >{{ $t('Delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['monitor:job:export']"
        >{{ $t('Export') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          icon="el-icon-s-operation"
          size="mini"
          @click="handleJobLog"
          v-hasPermi="['monitor:job:query']"
        >{{ $t('Log') }}</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="jobList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="$t('Job ID')" width="100" align="center" prop="jobId" />
      <el-table-column :label="$t('Job name')" align="center" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <a class="link-type" style="cursor:pointer" @click="handleView(scope.row)">{{ scope.row.jobName }}</a>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Job group')" align="center" prop="jobGroup">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_job_group" :value="scope.row.jobGroup"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Invocation target')" align="center" prop="invokeTarget" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Cron expression')" align="center" prop="cronExpression" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Status')" align="center">
        <template slot-scope="scope">
          <el-switch
            v-model="scope.row.status"
            active-value="0"
            inactive-value="1"
            @change="handleStatusChange(scope.row)"
          ></el-switch>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Actions')" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['monitor:job:edit']"
          >{{ $t('Edit') }}</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['monitor:job:remove']"
          >{{ $t('Delete') }}</el-button>
          <el-dropdown size="mini" @command="(command) => handleCommand(command, scope.row)" v-hasPermi="['monitor:job:changeStatus', 'monitor:job:query']">
            <el-button size="mini" type="text" icon="el-icon-d-arrow-right">{{ $t('More') }}</el-button>
            <el-dropdown-menu slot="dropdown">
              <el-dropdown-item command="handleRun" icon="el-icon-caret-right"
                v-hasPermi="['monitor:job:changeStatus']">{{ $t('Execute once') }}</el-dropdown-item>
              <el-dropdown-item command="handleJobLog" icon="el-icon-s-operation"
                v-hasPermi="['monitor:job:query']">{{ $t('Scheduling log') }}</el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- Add or modify scheduled task dialog box -->
    <el-dialog :title="title" :visible.sync="open" width="800px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-row>
          <el-col :span="12">
            <el-form-item :label="$t('Job name')" prop="jobName">
              <el-input v-model="form.jobName" :placeholder="$t('Please enter the task name')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('Job group')" prop="jobGroup">
              <el-select v-model="form.jobGroup" :placeholder="$t('Please select a task group')">
                <el-option
                  v-for="dict in dict.type.sys_job_group"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item prop="invokeTarget">
              <span slot="label">
                {{ $t('Call method') }}
                <el-tooltip placement="top">
                  <div slot="content">
                    {{ $t('Bean Call example：ryTask.ryParams(\u0027ry\u0027)') }}
                    <br />{{ $t('Static method example：com.ruoyi.quartz.task.RyTask.ryParams(\u0027ry\u0027)') }}
                    <br />{{ $t('Supported parameters: string, boolean, long, double, and integer') }}
                  </div>
                  <i class="el-icon-question"></i>
                </el-tooltip>
              </span>
              <el-input v-model="form.invokeTarget" :placeholder="$t('Please enter the calling target string')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="$t('Cron expression')" prop="cronExpression">
              <el-input v-model="form.cronExpression" :placeholder="$t('Enter Cron expression')">
                <template slot="append">
                  <el-button type="primary" @click="handleShowCron">
                    {{ $t('Generate expression') }}
                    <i class="el-icon-time el-icon--right"></i>
                  </el-button>
                </template>
              </el-input>
            </el-form-item>
          </el-col>
          <el-col :span="24" v-if="form.jobId !== undefined">
            <el-form-item :label="$t('Status')">
              <el-radio-group v-model="form.status">
                <el-radio
                  v-for="dict in dict.type.sys_job_status"
                  :key="dict.value"
                  :label="dict.value"
                >{{dict.label}}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('Execution strategy')" prop="misfirePolicy">
              <el-radio-group v-model="form.misfirePolicy" size="small">
                <el-radio-button label="1">{{ $t('Execute immediately') }}</el-radio-button>
                <el-radio-button label="2">{{ $t('Execute once') }}</el-radio-button>
                <el-radio-button label="3">{{ $t('Abort execution') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('Concurrent execution')" prop="concurrent">
              <el-radio-group v-model="form.concurrent" size="small">
                <el-radio-button label="0">{{ $t('Allowed') }}</el-radio-button>
                <el-radio-button label="1">{{ $t('Prohibited') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">{{ $t('Confirm') }} </el-button>
        <el-button @click="cancel">{{ $t('Cancel') }} </el-button>
      </div>
    </el-dialog>

    <el-dialog :title="$t('Cron expression builder')" :visible.sync="openCron" append-to-body destroy-on-close class="scrollbar">
      <crontab @hide="openCron=false" @fill="crontabFill" :expression="expression"></crontab>
    </el-dialog>

    <!-- Job log details -->
    <job-detail :visible.sync="openView" :row="form" type="job" />
  </div>
</template>

<script>
import { t } from '@/locales'

import { listJob, getJob, delJob, addJob, updateJob, runJob, changeJobStatus } from "@/api/monitor/job"
import JobDetail from './detail'
import Crontab from '@/components/Crontab'

export default {
  components: { Crontab, JobDetail },
  name: "Job",
  dicts: ['sys_job_group', 'sys_job_status'],
  data() {
    return {
      // Overlay
      loading: true,
      // Selected IDs
      ids: [],
      // Disable unless exactly one row is selected
      single: true,
      // Disable when no rows are selected
      multiple: true,
      // Show search filters
      showSearch: true,
      // Total rows
      total: 0,
      // Scheduled task table data
      jobList: [],
      // Dialog title
      title: "",
      // Dialog visibility
      open: false,
      // Whether to display the detailed popup layer
      openView: false,
      // Whether to display Cron Expression popup layer
      openCron: false,
      // Incoming expression
      expression: "",
      // Query parameters
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        jobName: undefined,
        jobGroup: undefined,
        status: undefined
      },
      // Form values
      form: {},
      // Form validation
      rules: {
        jobName: [
          { required: true, message: t("Job name cannot be empty"), trigger: "blur" }
        ],
        invokeTarget: [
          { required: true, message: t("The calling target string cannot be empty"), trigger: "blur" }
        ],
        cronExpression: [
          { required: true, message: t("cron The execution expression cannot be empty"), trigger: "blur" }
        ]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** Query scheduled task list */
    getList() {
      this.loading = true
      listJob(this.queryParams).then(response => {
        this.jobList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    // Task team name dictionary translation
    jobGroupFormat(row, column) {
      return this.selectDictLabel(this.dict.type.sys_job_group, row.jobGroup)
    },
    // Cancel action
    cancel() {
      this.open = false
      this.reset()
    },
    // Reset form
    reset() {
      this.form = {
        jobId: undefined,
        jobName: undefined,
        jobGroup: undefined,
        invokeTarget: undefined,
        cronExpression: undefined,
        misfirePolicy: 1,
        concurrent: 1,
        status: "0"
      }
      this.resetForm("form")
    },
    /** Search action */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    /** Reset search */
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    // Selected rows
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.jobId)
      this.single = selection.length != 1
      this.multiple = !selection.length
    },
    // More action triggers
    handleCommand(command, row) {
      switch (command) {
        case "handleRun":
          this.handleRun(row)
          break
        case "handleView":
          this.handleView(row)
          break
        case "handleJobLog":
          this.handleJobLog(row)
          break
        default:
          break
      }
    },
    // Job status modification
    handleStatusChange(row) {
      const action = row.status === "0" ? t('Enable') : t('Disable')
      this.$modal.confirm(t('{action} job "{name}"?', { action, name: row.jobName })).then(function() {
        return changeJobStatus(row.jobId, row.status)
      }).then(() => {
        this.$modal.msgSuccess(t("Job status updated"))
      }).catch(function() {
        row.status = row.status === "0" ? "1" : "0"
      })
    },
    /* Execute once immediately */
    handleRun(row) {
      this.$modal.confirm(t('Run job "{name}" now?', { name: row.jobName })).then(function() {
        return runJob(row.jobId, row.jobGroup)
      }).then(() => {
        this.$modal.msgSuccess(t("Execution successful"))
      }).catch(() => {})
    },
    /** Task details */
    handleView(row) {
      getJob(row.jobId).then(response => {
        this.form = response.data
        this.openView = true
      })
    },
    /** Cron expression button operation */
    handleShowCron() {
      this.expression = this.form.cronExpression
      this.openCron = true
    },
    /** Return the value after confirmation */
    crontabFill(value) {
      this.form.cronExpression = value
    },
    /** Task log list query */
    handleJobLog(row) {
      const jobId = row.jobId || 0
      this.$router.push('/monitor/job-log/index/' + jobId)
    },
    /** Add action */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = t("Add task")
    },
    /** Edit action */
    handleUpdate(row) {
      this.reset()
      const jobId = row.jobId || this.ids
      getJob(jobId).then(response => {
        this.form = response.data
        this.open = true
        this.title = t("Modify tasks")
      })
    },
    /** Submit action */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.jobId != undefined) {
            updateJob(this.form).then(() => {
              this.$modal.msgSuccess(t("Updated successfully"))
              this.open = false
              this.getList()
            })
          } else {
            addJob(this.form).then(() => {
              this.$modal.msgSuccess(t("Added successfully"))
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    /** Delete action */
    handleDelete(row) {
      const jobIds = row.jobId || this.ids
      this.$modal.confirm(t('Delete scheduled jobs with IDs "{ids}"?', { ids: jobIds })).then(function() {
        return delJob(jobIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(t("Deleted successfully"))
      }).catch(() => {})
    },
    /** Export action */
    handleExport() {
      this.download('monitor/job/export', {
        ...this.queryParams
      }, `job_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>
