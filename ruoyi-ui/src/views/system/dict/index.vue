<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item :label="$t('Dictionary name')" prop="dictName">
        <el-input
          v-model="queryParams.dictName"
          :placeholder="$t('Please enter the dictionary name')"
          clearable
          style="width: 240px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Dictionary type')" prop="dictType">
        <el-input
          v-model="queryParams.dictType"
          :placeholder="$t('Please enter dictionary type')"
          clearable
          style="width: 240px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Status')" prop="status">
        <el-select
          v-model="queryParams.status"
          :placeholder="$t('Dictionary status')"
          clearable
          style="width: 240px"
        >
          <el-option
            v-for="dict in dict.type.sys_normal_disable"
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
          v-hasPermi="['system:dict:add']"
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
          v-hasPermi="['system:dict:edit']"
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
          v-hasPermi="['system:dict:remove']"
        >{{ $t('Delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['system:dict:export']"
        >{{ $t('Export') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-refresh"
          size="mini"
          @click="handleRefreshCache"
          v-hasPermi="['system:dict:remove']"
        >{{ $t('Refresh cache') }}</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="typeList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="$t('dictionary number')" align="center" prop="dictId" />
      <el-table-column :label="$t('Dictionary name')" align="center" prop="dictName" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Dictionary type')" align="center" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <a class="link-type" style="cursor:pointer" @click="handleViewData(scope.row)">{{ scope.row.dictType }}</a>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Status')" align="center" prop="status">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/>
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
            v-hasPermi="['system:dict:edit']"
          >{{ $t('Edit') }}</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-s-operation"
            @click="handleDataList(scope.row)"
            v-hasPermi="['system:dict:edit']"
          >{{ $t('list') }}</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['system:dict:remove']"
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
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item :label="$t('Dictionary name')" prop="dictName">
          <el-input v-model="form.dictName" :placeholder="$t('Please enter the dictionary name')" />
        </el-form-item>
        <el-form-item prop="dictType">
          <el-input v-model="form.dictType" :placeholder="$t('Please enter dictionary type')" maxlength="100" />
          <span slot="label">
            <el-tooltip :content="$t('in data storage Key value，e.g.：sys_user_sex')" placement="top">
              <i class="el-icon-question"></i>
            </el-tooltip>
            {{ $t('Dictionary type') }}
          </span>
        </el-form-item>
        <el-form-item :label="$t('Status')" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio
              v-for="dict in dict.type.sys_normal_disable"
              :key="dict.value"
              :label="dict.value"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="$t('Notes')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :placeholder="$t('Enter content')"></el-input>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">{{ $t('Confirm') }} </el-button>
        <el-button @click="cancel">{{ $t('Cancel') }} </el-button>
      </div>
    </el-dialog>

    <dict-data-drawer :visible.sync="drawerVisible" :row="drawerRow" />
  </div>
</template>

<script>
import { t } from '@/locales'

import DictDataDrawer from './detail'
import { listType, getType, delType, addType, updateType, refreshCache } from "@/api/system/dict/type"

export default {
  name: "Dict",
  components: { DictDataDrawer },
  dicts: ['sys_normal_disable'],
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
      // Dictionary table data
      typeList: [],
      // Dialog title
      title: "",
      // Dialog visibility
      open: false,
      // Dictionary data drawer status
      drawerVisible: false,
      // Dictionary data information
      drawerRow: {},
      // Date range
      dateRange: [],
      // Query parameters
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        dictName: undefined,
        dictType: undefined,
        status: undefined
      },
      // Form values
      form: {},
      // Form validation
      rules: {
        dictName: [
          { required: true, message: t("Dictionary name cannot be empty"), trigger: "blur" }
        ],
        dictType: [
          { required: true, message: t("Dictionary type cannot be empty"), trigger: "blur" }
        ]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** Query dictionary type list */
    getList() {
      this.loading = true
      listType(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
          this.typeList = response.rows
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
        dictId: undefined,
        dictName: undefined,
        dictType: undefined,
        status: "0",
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
      this.title = t("Add dictionary type")
    },
    // Selected rows
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.dictId)
      this.single = selection.length != 1
      this.multiple = !selection.length
    },
    /** Dictionary data drawer display information */
    handleViewData(row) {
      this.drawerRow = row
      this.drawerVisible = true
    },
    /** Dictionary data list page */
    handleDataList(row) {
      this.$tab.openPage(t("Dictionary data"), '/system/dict-data/index/' + row.dictId)
    },
    /** Edit action */
    handleUpdate(row) {
      this.reset()
      const dictId = row.dictId || this.ids
      getType(dictId).then(response => {
        this.form = response.data
        this.open = true
        this.title = t("Modify dictionary type")
      })
    },
    /** Submit action */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.dictId != undefined) {
            updateType(this.form).then(() => {
              this.$modal.msgSuccess(t("Updated successfully"))
              this.open = false
              this.getList()
            })
          } else {
            addType(this.form).then(() => {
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
      const dictIds = row.dictId || this.ids
      this.$modal.confirm(t('Delete dictionaries with IDs "{ids}"?', { ids: dictIds })).then(function() {
        return delType(dictIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(t("Deleted successfully"))
      }).catch(() => {})
    },
    /** Export action */
    handleExport() {
      this.download('system/dict/type/export', {
        ...this.queryParams
      }, `type_${new Date().getTime()}.xlsx`)
    },
    /** Refresh cache button operation */
    handleRefreshCache() {
      refreshCache().then(() => {
        this.$modal.msgSuccess(t("Refresh successful"))
        this.$store.dispatch('dict/cleanDict')
      })
    }
  }
}
</script>
