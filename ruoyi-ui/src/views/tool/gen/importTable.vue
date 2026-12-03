<template>
  <!-- Import table -->
  <el-dialog :title="$t('Import table')" :visible.sync="visible" width="800px" top="5vh" append-to-body>
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true">
      <el-form-item :label="$t('Table name')" prop="tableName">
        <el-input
          v-model="queryParams.tableName"
          :placeholder="$t('Please enter the table name')"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Table description')" prop="tableComment">
        <el-input
          v-model="queryParams.tableComment"
          :placeholder="$t('Please enter a table description')"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('Search') }}</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">{{ $t('Reset') }}</el-button>
      </el-form-item>
    </el-form>
    <el-row>
      <el-table @row-click="clickRow" ref="table" :data="dbTableList" @selection-change="handleSelectionChange" height="260px">
        <el-table-column type="selection" width="55"></el-table-column>
        <el-table-column prop="tableName" :label="$t('Table name')" :show-overflow-tooltip="true"></el-table-column>
        <el-table-column prop="tableComment" :label="$t('Table description')" :show-overflow-tooltip="true"></el-table-column>
        <el-table-column prop="createTime" :label="$t('Created at')"></el-table-column>
        <el-table-column prop="updateTime" :label="$t('Update time')"></el-table-column>
      </el-table>
      <pagination
        v-show="total>0"
        :total="total"
        :page.sync="queryParams.pageNum"
        :limit.sync="queryParams.pageSize"
        @pagination="getList"
      />
    </el-row>
    <div slot="footer" class="dialog-footer">
      <el-button type="primary" @click="handleImportTable">{{ $t('Confirm') }} </el-button>
      <el-button @click="visible = false">{{ $t('Cancel') }} </el-button>
    </div>
  </el-dialog>
</template>

<script>
import { t } from '@/locales'

import { listDbTable, importTable } from "@/api/tool/gen"
export default {
  data() {
    return {
      // Overlay
      visible: false,
      // Select array value
      tables: [],
      // Total rows
      total: 0,
      // Table data
      dbTableList: [],
      // Query parameters
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        tableName: undefined,
        tableComment: undefined
      }
    }
  },
  methods: {
    // Show pop-up box
    show() {
      this.getList()
      this.visible = true
    },
    clickRow(row) {
      this.$refs.table.toggleRowSelection(row)
    },
    // Selected rows
    handleSelectionChange(selection) {
      this.tables = selection.map(item => item.tableName)
    },
    // Query table data
    getList() {
      listDbTable(this.queryParams).then(res => {
        if (res.code === 200) {
          this.dbTableList = res.rows
          this.total = res.total
        }
      })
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
    /** Import button operations */
    handleImportTable() {
      const tableNames = this.tables.join(",")
      if (tableNames == "") {
        this.$modal.msgError(t("Please select the table to import"))
        return
      }
      importTable({ tables: tableNames, tplWebType: 'element-ui' }).then(res => {
        this.$modal.msgSuccess(res.msg)
        if (res.code === 200) {
          this.visible = false
          this.$emit("ok")
        }
      })
    }
  }
}
</script>
