<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item :label="$t('Parameter name')" prop="configName">
        <el-input
          v-model="queryParams.configName"
          :placeholder="$t('Please enter parameter name')"
          clearable
          style="width: 240px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Parameter key name')" prop="configKey">
        <el-input
          v-model="queryParams.configKey"
          :placeholder="$t('Please enter the parameter key name')"
          clearable
          style="width: 240px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Built-in system')" prop="configType">
        <el-select v-model="queryParams.configType" :placeholder="$t('Built-in system')" clearable>
          <el-option
            v-for="dict in dict.type.sys_yes_no"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="$t('Created at')">
        <el-date-picker
          v-model="dateRange"
          style="width: 240px"
          value-format="yyyy-MM-dd"
          type="daterange"
          range-separator="-"
          :start-placeholder="$t('Start date')"
          :end-placeholder="$t('End date')"
        ></el-date-picker>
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
          v-hasPermi="['system:config:add']"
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
          v-hasPermi="['system:config:edit']"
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
          v-hasPermi="['system:config:remove']"
        >{{ $t('Delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['system:config:export']"
        >{{ $t('Export') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-refresh"
          size="mini"
          @click="handleRefreshCache"
          v-hasPermi="['system:config:remove']"
        >{{ $t('Refresh cache') }}</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="configList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="$t('Parameter primary key')" align="center" prop="configId" />
      <el-table-column :label="$t('Parameter name')" align="center" prop="configName" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Parameter key name')" align="center" prop="configKey" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Parameter key value')" align="center" prop="configValue" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Built-in system')" align="center" prop="configType">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_yes_no" :value="scope.row.configType"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Notes')" align="center" prop="remark" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Created at')" align="center" prop="createTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Actions')" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['system:config:edit']"
          >{{ $t('Edit') }}</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['system:config:remove']"
          >{{ $t('Delete') }}</el-button>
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

    <!-- Add or modify parameter configuration dialog box -->
    <el-dialog :title="title" :visible.sync="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item :label="$t('Parameter name')" prop="configName">
          <el-input v-model="form.configName" :placeholder="$t('Please enter parameter name')" />
        </el-form-item>
        <el-form-item :label="$t('Parameter key name')" prop="configKey">
          <el-input v-model="form.configKey" :placeholder="$t('Please enter the parameter key name')" />
        </el-form-item>
        <el-form-item :label="$t('Parameter key value')" prop="configValue">
          <el-input v-model="form.configValue" type="textarea" :placeholder="$t('Please enter the parameter key value')" />
        </el-form-item>
        <el-form-item :label="$t('Built-in system')" prop="configType">
          <el-radio-group v-model="form.configType">
            <el-radio
              v-for="dict in dict.type.sys_yes_no"
              :key="dict.value"
              :label="dict.value"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="$t('Notes')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :placeholder="$t('Enter content')" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">{{ $t('Confirm') }} </el-button>
        <el-button @click="cancel">{{ $t('Cancel') }} </el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { t } from '@/locales'

import { listConfig, getConfig, delConfig, addConfig, updateConfig, refreshCache } from "@/api/system/config"

export default {
  name: "Config",
  dicts: ['sys_yes_no'],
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
      // Parameter table data
      configList: [],
      // Dialog title
      title: "",
      // Dialog visibility
      open: false,
      // Date range
      dateRange: [],
      // Query parameters
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        configName: undefined,
        configKey: undefined,
        configType: undefined
      },
      // Form values
      form: {},
      // Form validation
      rules: {
        configName: [
          { required: true, message: t("Parameter name cannot be empty"), trigger: "blur" }
        ],
        configKey: [
          { required: true, message: t("Parameter key name cannot be empty"), trigger: "blur" }
        ],
        configValue: [
          { required: true, message: t("Parameter key value cannot be empty"), trigger: "blur" }
        ]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** Query parameter list */
    getList() {
      this.loading = true
      listConfig(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
          this.configList = response.rows
          this.total = response.total
          this.loading = false
        }
      )
    },
    // Cancel action
    cancel() {
      this.open = false
      this.reset()
    },
    // Reset form
    reset() {
      this.form = {
        configId: undefined,
        configName: undefined,
        configKey: undefined,
        configValue: undefined,
        configType: "Y",
        remark: undefined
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
      this.dateRange = []
      this.resetForm("queryForm")
      this.handleQuery()
    },
    /** Add action */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = t("Add parameters")
    },
    // Selected rows
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.configId)
      this.single = selection.length != 1
      this.multiple = !selection.length
    },
    /** Edit action */
    handleUpdate(row) {
      this.reset()
      const configId = row.configId || this.ids
      getConfig(configId).then(response => {
        this.form = response.data
        this.open = true
        this.title = t("Modify parameters")
      })
    },
    /** Submit action */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.configId != undefined) {
            updateConfig(this.form).then(() => {
              this.$modal.msgSuccess(t("Updated successfully"))
              this.open = false
              this.getList()
            })
          } else {
            addConfig(this.form).then(() => {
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
      const configIds = row.configId || this.ids
      this.$modal.confirm(t('Delete configuration entries with IDs "{ids}"?', { ids: configIds })).then(function() {
        return delConfig(configIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(t("Deleted successfully"))
      }).catch(() => {})
    },
    /** Export action */
    handleExport() {
      this.download('system/config/export', {
        ...this.queryParams
      }, `config_${new Date().getTime()}.xlsx`)
    },
    /** Refresh cache button operation */
    handleRefreshCache() {
      refreshCache().then(() => {
        this.$modal.msgSuccess(t("Refresh successful"))
      })
    }
  }
}
</script>
