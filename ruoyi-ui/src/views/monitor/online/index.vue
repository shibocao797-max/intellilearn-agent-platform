<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" label-width="68px">
      <el-form-item :label="$t('Login address')" prop="ipaddr">
        <el-input
          v-model="queryParams.ipaddr"
          :placeholder="$t('Please enter the login address')"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Username')" prop="userName">
        <el-input
          v-model="queryParams.userName"
          :placeholder="$t('Enter username')"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('Search') }}</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">{{ $t('Reset') }}</el-button>
      </el-form-item>

    </el-form>
    <el-table
      v-loading="loading"
      :data="list.slice((pageNum-1)*pageSize,pageNum*pageSize)"
      style="width: 100%;"
    >
      <el-table-column :label="$t('No.')" type="index" align="center">
        <template slot-scope="scope">
          <span>{{(pageNum - 1) * pageSize + scope.$index + 1}}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('session number')" align="center" prop="tokenId" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Login name')" align="center" prop="userName" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Department name')" align="center" prop="deptName" />
      <el-table-column :label="$t('Host')" align="center" prop="ipaddr" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Login location')" align="center" prop="loginLocation" :show-overflow-tooltip="true" />
      <el-table-column :label="$t('Browser')" align="center" prop="browser" />
      <el-table-column :label="$t('Operating system')" align="center" prop="os" />
      <el-table-column :label="$t('Login time')" align="center" prop="loginTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.loginTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('Actions')" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleForceLogout(scope.row)"
            v-hasPermi="['monitor:online:forceLogout']"
          >{{ $t('Forced retreat') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="pageNum" :limit.sync="pageSize" />
  </div>
</template>

<script>
import { t } from '@/locales'

import { list, forceLogout } from "@/api/monitor/online"

export default {
  name: "Online",
  data() {
    return {
      // Overlay
      loading: true,
      // Total rows
      total: 0,
      // Tabular data
      list: [],
      pageNum: 1,
      pageSize: 10,
      // Query parameters
      queryParams: {
        ipaddr: undefined,
        userName: undefined
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** Query login log list */
    getList() {
      this.loading = true
      list(this.queryParams).then(response => {
        this.list = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    /** Search action */
    handleQuery() {
      this.pageNum = 1
      this.getList()
    },
    /** Reset search */
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    /** Forced back button operation */
    handleForceLogout(row) {
      this.$modal.confirm(t('Force user "{name}" to sign out?', { name: row.userName })).then(function() {
        return forceLogout(row.tokenId)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess(t("Forced withdrawal successful"))
      }).catch(() => {})
    }
  }
}
</script>

