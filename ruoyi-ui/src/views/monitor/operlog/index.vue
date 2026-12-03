<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item :label="$t('Operation address')" prop="operIp">
        <el-input
          v-model="queryParams.operIp"
          :placeholder="$t('Please enter the operation address')"
          clearable
          style="width: 240px;"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('System module')" prop="title">
        <el-input
          v-model="queryParams.title"
          :placeholder="$t('Please enter the system module')"
          clearable
          style="width: 240px;"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Operator')" prop="operName">
        <el-input
          v-model="queryParams.operName"
          :placeholder="$t('Please enter the operator')"
          clearable
          style="width: 240px;"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Type')" prop="businessType">
        <el-select
          v-model="queryParams.businessType"
          :placeholder="$t('Operation type')"
          clearable
          style="width: 240px"
        >
          <el-option
            v-for="dict in dict.type.sys_oper_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="$t('Status')" prop="status">
        <el-select
          v-model="queryParams.status"
          :placeholder="$t('Operation status')"
          clearable
          style="width: 240px"
        >
          <el-option
            v-for="dict in dict.type.sys_common_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="$t('Operation time')">
        <el-date-picker
          v-model="dateRange"
          style="width: 240px"
          value-format="yyyy-MM-dd HH:mm:ss"
          type="daterange"
          range-separator="-"
          :start-placeholder="$t('Start date')"
          :end-placeholder="$t('End date')"
          :default-time="['00:00:00', '23:59:59']"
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
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['monitor:operlog:remove']"
        >{{ $t('Delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          @click="handleClean"
          v-hasPermi="['monitor:operlog:remove']"
        >{{ $t('Clear') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['monitor:operlog:export']"
        >{{ $t('Export') }}</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table ref="tables" v-loading="loading" :data="list" @selection-change="handleSelectionChange" :default-sort="defaultSort" @sort-change="handleSortChange">
      <el-table-column type="selection" width="50" align="center" />
      <el-table-column :label="$t('Log number')" align="center" prop="operId" />
      <el-table-column :label="$t('System module')" align="center" prop="title" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Operation type')" align="center" prop="businessType">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_oper_type" :value="scope.row.businessType"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Operator')" align="center" prop="operName" width="110" :show-overflow-tooltip="true" sortable="custom" :sort-orders="['descending', 'ascending']" />
      <el-table-column :label="$t('Operation address')" align="center" prop="operIp" width="130" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Operating location')" align="center" prop="operLocation" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Operation status')" align="center" prop="status">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_common_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Operation date')" align="center" prop="operTime" width="160" sortable="custom" :sort-orders="['descending', 'ascending']">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.operTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Time consuming')" align="center" prop="costTime" width="110" :show-overflow-tooltip="true" sortable="custom" :sort-orders="['descending', 'ascending']">
        <template slot-scope="scope">
          <span>{{ scope.row.costTime }}milliseconds</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Actions')" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleDetail(scope.row,scope.index)"
            v-hasPermi="['monitor:operlog:query']"
          >{{ $t('Details') }}</el-button>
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

    <operlog-detail :visible.sync="detailVisible" :row="detailRow" />
  </div>
</template>

<script>
import { t } from '@/locales'

import OperlogDetail from './detail'
import { list, delOperlog, cleanOperlog } from "@/api/monitor/operlog"

export default {
  name: "Operlog",
  components: { OperlogDetail },
  dicts: ['sys_oper_type', 'sys_common_status'],
  data() {
    return {
      // Overlay
      loading: true,
      // Selected IDs
      ids: [],
      // Disable when no rows are selected
      multiple: true,
      // Show search filters
      showSearch: true,
      // Total rows
      total: 0,
      // Tabular data
      list: [],
      // Dialog visibility
      detailVisible: false,
      detailRow: {},
      // Date range
      dateRange: [],
      // Default sorting
      defaultSort: { prop: "operTime", order: "descending" },
      // Form values
      form: {},
      // Query parameters
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        operIp: undefined,
        title: undefined,
        operName: undefined,
        businessType: undefined,
        status: undefined
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** Query login log */
    getList() {
      this.loading = true
      list(this.addDateRange(this.queryParams, this.dateRange)).then( response => {
          this.list = response.rows
          this.total = response.total
          this.loading = false
        }
      )
    },
    // Detailed button operations
    handleDetail(row) {
      this.detailRow = row
      this.detailVisible = true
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
      this.queryParams.pageNum = 1
      this.$refs.tables.sort(this.defaultSort.prop, this.defaultSort.order)
    },
    /** Selected rows */
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.operId)
      this.multiple = !selection.length
    },
    /** Sorting trigger events */
    handleSortChange(column, prop, order) {
      this.queryParams.orderByColumn = column.prop
      this.queryParams.isAsc = column.order
      this.getList()
    },
    /** Delete action */
    handleDelete(row) {
      const operIds = row.operId || this.ids
      this.$modal.confirm(t('Delete operation logs with IDs "{ids}"?', { ids: operIds })).then(function() {
        return delOperlog(operIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(t("Deleted successfully"))
      }).catch(() => {})
    },
    /** Clear button operation */
    handleClean() {
      this.$modal.confirm(t('Clear all operation logs?')).then(function() {
        return cleanOperlog()
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(t("Cleared successfully"))
      }).catch(() => {})
    },
    /** Export action */
    handleExport() {
      this.download('monitor/operlog/export', {
        ...this.queryParams
      }, `operlog_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>

