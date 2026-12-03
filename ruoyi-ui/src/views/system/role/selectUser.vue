<template>
  <!-- Authorized User -->
  <el-dialog :title="$t('Select user')" :visible.sync="visible" width="800px" top="5vh" append-to-body>
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true">
      <el-form-item :label="$t('Username')" prop="userName">
        <el-input
          v-model="queryParams.userName"
          :placeholder="$t('Enter username')"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="$t('Phone number')" prop="phonenumber">
        <el-input
          v-model="queryParams.phonenumber"
          :placeholder="$t('Please enter your mobile phone number')"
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
      <el-table @row-click="clickRow" ref="table" :data="userList" @selection-change="handleSelectionChange" height="260px">
        <el-table-column type="selection" width="55"></el-table-column>
        <el-table-column :label="$t('Username')" prop="userName" :show-overflow-tooltip="true" />
        <el-table-column :label="$t('Display name')" prop="nickName" :show-overflow-tooltip="true" />
        <el-table-column :label="$t('Email')" prop="email" :show-overflow-tooltip="true" />
        <el-table-column :label="$t('Mobile phone')" prop="phonenumber" :show-overflow-tooltip="true" />
        <el-table-column :label="$t('Status')" align="center" prop="status">
          <template slot-scope="scope">
            <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/>
          </template>
        </el-table-column>
        <el-table-column :label="$t('Created at')" align="center" prop="createTime" width="180">
          <template slot-scope="scope">
            <span>{{ parseTime(scope.row.createTime) }}</span>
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
    </el-row>
    <div slot="footer" class="dialog-footer">
      <el-button type="primary" @click="handleSelectUser">{{ $t('Confirm') }} </el-button>
      <el-button @click="visible = false">{{ $t('Cancel') }} </el-button>
    </div>
  </el-dialog>
</template>

<script>
import { t } from '@/locales'

import { unallocatedUserList, authUserSelectAll } from "@/api/system/role"
export default {
  dicts: ['sys_normal_disable'],
  props: {
    // role number
    roleId: {
      type: [Number, String]
    }
  },
  data() {
    return {
      // Overlay
      visible: false,
      // Select array value
      userIds: [],
      // Total rows
      total: 0,
      // Unauthorized user data
      userList: [],
      // Query parameters
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        roleId: undefined,
        userName: undefined,
        phonenumber: undefined
      }
    }
  },
  methods: {
    // Show pop-up box
    show() {
      this.queryParams.roleId = this.roleId
      this.getList()
      this.visible = true
    },
    clickRow(row) {
      this.$refs.table.toggleRowSelection(row)
    },
    // Selected rows
    handleSelectionChange(selection) {
      this.userIds = selection.map(item => item.userId)
    },
    // Query table data
    getList() {
      unallocatedUserList(this.queryParams).then(res => {
        this.userList = res.rows
        this.total = res.total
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
    /** Select authorized user operations */
    handleSelectUser() {
      const roleId = this.queryParams.roleId
      const userIds = this.userIds.join(",")
      if (userIds == "") {
        this.$modal.msgError(t("Please select the user to assign"))
        return
      }
      authUserSelectAll({ roleId: roleId, userIds: userIds }).then(res => {
        this.$modal.msgSuccess(res.msg)
        this.visible = false
        this.$emit("ok")
      }) 
    }
  }
}
</script>
